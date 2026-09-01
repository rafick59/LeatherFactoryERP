package com.leatherfactoryerp.auth;

import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Construit le jeton de session à partir du rôle stocké en base : un rôle donne
 * son autorité {@code ROLE_*} et l'ensemble de ses permissions {@code PERM_*}.
 */
final class SessionAuthentication {
    private SessionAuthentication() {}

    static UsernamePasswordAuthenticationToken of(String username, UserRole role) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        role.permissions().forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission.authority())));
        return new UsernamePasswordAuthenticationToken(username, null, authorities);
    }
}
