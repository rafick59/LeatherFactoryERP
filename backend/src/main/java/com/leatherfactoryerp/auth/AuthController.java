package com.leatherfactoryerp.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService authService, SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/login")
    public Map<String, UserResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        UserResponse user = authService.login(request.username(), request.password());
        // Protection contre la fixation de session : seule une session préexistante change d'identifiant.
        // Une session neuve est créée par le dépôt de contexte ci-dessous.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(SessionAuthentication.of(user.username(), user.role()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        return Map.of("user", user);
    }

    @GetMapping("/me")
    public Map<String, UserResponse> me(Authentication authentication) {
        return Map.of("user", authService.findByUsername(authentication.getName()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }

    @PutMapping("/profile")
    public UserResponse updateProfile(Authentication authentication, @Valid @RequestBody UpdateProfileRequest request) {
        return authService.updateProfileByUsername(authentication.getName(), request);
    }

    @PutMapping("/profile/password")
    public UserResponse changeOwnPassword(Authentication authentication, @Valid @RequestBody ChangeOwnPasswordRequest request) {
        return authService.changeOwnPassword(authentication.getName(), request.currentPassword(), request.newPassword());
    }
}
