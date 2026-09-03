package com.leatherfactoryerp.auth;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Matrice d'autorisation de l'ERP. Chaque règle s'appuie sur une {@link Permission},
 * jamais sur un rôle codé en dur : ajouter un rôle revient à déclarer ses permissions
 * dans {@link UserRole}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean public BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            AppUserRepository userRepository
    ) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
            .addFilterAfter(new SessionIntegrityFilter(userRepository), SecurityContextHolderFilter.class)
            .authorizeHttpRequests(auth -> auth
                // Sans cette règle, une 404 ou une 405 repart vers /error et ressort en 401.
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                .requestMatchers("/actuator/**", "/api/login", "/api/health").permitAll()
                .requestMatchers("/api/me", "/api/logout", "/api/profile", "/api/profile/**").authenticated()

                // Administration des comptes et des rôles : direction uniquement.
                .requestMatchers("/api/users/**").hasAuthority(Permission.USERS_MANAGE.authority())

                // Achats : montants fournisseurs, réservés au siège administratif.
                .requestMatchers(HttpMethod.GET, "/api/purchases/**").hasAuthority(Permission.PURCHASES_VIEW.authority())
                .requestMatchers("/api/purchases/**").hasAuthority(Permission.PURCHASES_MANAGE.authority())

                // Réceptions disponibles pour la mise en lots.
                .requestMatchers(HttpMethod.GET, "/api/receptions").hasAuthority(Permission.LOTS_COMPOSE.authority())

                // Fiches de production : lecture pour qui voit les lots, saisie pour l'atelier.
                .requestMatchers(HttpMethod.GET, "/api/treatments/**").hasAuthority(Permission.LOTS_VIEW.authority())
                .requestMatchers("/api/treatments/**").hasAuthority(Permission.PRODUCTION_MANAGE.authority())

                // Ventes et comptabilité : jamais accessibles à la production.
                .requestMatchers(HttpMethod.GET, "/api/sales/**").hasAuthority(Permission.SALES_VIEW.authority())
                .requestMatchers("/api/sales/**").hasAuthority(Permission.SALES_MANAGE.authority())
                .requestMatchers(HttpMethod.GET, "/api/accounting/**").hasAuthority(Permission.ACCOUNTING_VIEW.authority())
                .requestMatchers("/api/accounting/**").hasAuthority(Permission.ACCOUNTING_MANAGE.authority())

                // Atelier : mise en lots, saisie des traitements et réapprovisionnement chimique.
                .requestMatchers(HttpMethod.POST, "/api/lots").hasAuthority(Permission.LOTS_COMPOSE.authority())
                .requestMatchers(HttpMethod.GET, "/api/lots/*/composition", "/api/lots/*/dossier.pdf")
                    .hasAuthority(Permission.LOTS_VIEW.authority())
                .requestMatchers(HttpMethod.POST, "/api/lots/**").hasAuthority(Permission.PRODUCTION_MANAGE.authority())
                .requestMatchers(HttpMethod.GET, "/api/lots/**").hasAuthority(Permission.LOTS_VIEW.authority())
                .requestMatchers(HttpMethod.POST, "/api/chemicals/**").hasAuthority(Permission.STOCK_CHEMICALS_MANAGE.authority())
                .requestMatchers(HttpMethod.GET, "/api/chemicals/**", "/api/products", "/api/finished-products")
                    .hasAuthority(Permission.STOCK_VIEW.authority())

                // « /** » ne couvre pas le chemin nu : marquer une notification lue relève du
                // même droit que la voir, les deux motifs sont donc listés.
                .requestMatchers("/api/dashboard", "/api/notifications", "/api/notifications/**")
                    .hasAuthority(Permission.DASHBOARD_VIEW.authority())
                .anyRequest().authenticated())
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint((request, response, ex) ->
                    writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentification requise."))
                .accessDeniedHandler((request, response, ex) ->
                    writeJson(response, HttpServletResponse.SC_FORBIDDEN, "Votre rôle ne donne pas accès à cette ressource.")))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.logoutUrl("/api/logout")
                .logoutSuccessHandler((request, response, auth) -> response.setStatus(HttpServletResponse.SC_NO_CONTENT)));
        return http.build();
    }

    private static void writeJson(HttpServletResponse response, int status, String message) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
