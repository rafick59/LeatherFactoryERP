package com.leatherfactoryerp.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Une session ouverte ne doit pas survivre à la désactivation d'un compte ni conserver
 * les droits d'un rôle qui a changé entre-temps : les autorités sont reconstruites
 * depuis la base à chaque requête authentifiée.
 */
public class SessionIntegrityFilter extends OncePerRequestFilter {
    private final AppUserRepository userRepository;

    public SessionIntegrityFilter(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var context = SecurityContextHolder.getContext();
        var authentication = context.getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            var user = userRepository.findByUsername(authentication.getName()).orElse(null);
            if (user == null || !user.isActif()) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) session.invalidate();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"message\":\"Session expirée ou compte désactivé.\"}");
                return;
            }
            context.setAuthentication(SessionAuthentication.of(user.getUsername(), user.getRole()));
        }
        chain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator") || path.equals("/api/login") || path.equals("/api/health");
    }
}
