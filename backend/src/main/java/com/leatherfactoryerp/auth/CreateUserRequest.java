package com.leatherfactoryerp.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank String fullName,
        @NotBlank @Size(min = 6, message = "Le mot de passe doit contenir au moins 6 caractères.") String password,
        @NotNull(message = "Rôle obligatoire.") UserRole role,
        @NotBlank @Pattern(regexp = "^[01][0-9]{7}$", message = "CIN incorrect : 8 chiffres, commençant par 0 ou 1.")
        String cin,
        String address,
        @NotBlank @Pattern(regexp = "^[24579][0-9]{7}$", message = "Numéro de téléphone incorrect : 8 chiffres, commençant par 2, 4, 5, 7 ou 9.")
        String phone,
        boolean active
) {}
