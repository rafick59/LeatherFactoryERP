package com.leatherfactoryerp.auth;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public record RoleResponse(UserRole id, String label, List<Permission> permissions) {
    public static List<RoleResponse> all() {
        return Arrays.stream(UserRole.values())
                .map(role -> new RoleResponse(role, role.getLabel(),
                        role.permissions().stream().sorted(Comparator.comparing(Enum::name)).toList()))
                .toList();
    }
}
