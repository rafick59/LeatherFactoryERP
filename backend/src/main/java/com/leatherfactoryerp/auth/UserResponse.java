package com.leatherfactoryerp.auth;

import java.util.Comparator;
import java.util.List;

public record UserResponse(
        String id,
        String username,
        String fullName,
        UserRole role,
        String roleLabel,
        List<Permission> permissions,
        String cin,
        String adresse,
        String telephone,
        boolean actif
) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getId().toString(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getRole().getLabel(),
                user.getRole().permissions().stream().sorted(Comparator.comparing(Enum::name)).toList(),
                user.getCin(),
                user.getAdresse(),
                user.getTelephone(),
                user.isActif()
        );
    }
}
