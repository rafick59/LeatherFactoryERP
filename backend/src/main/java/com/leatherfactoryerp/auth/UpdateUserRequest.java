package com.leatherfactoryerp.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UpdateUserRequest(
        String address,
        @NotBlank @Pattern(regexp = "^[24579][0-9]{7}$", message = "Numéro de téléphone incorrect : 8 chiffres, commençant par 2, 4, 5, 7 ou 9.")
        String phone,
        @NotNull(message = "Rôle obligatoire.") UserRole role,
        boolean active
) {}
