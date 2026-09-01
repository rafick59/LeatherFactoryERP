package com.leatherfactoryerp.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeOwnPasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 6, message = "Le nouveau mot de passe doit contenir au moins 6 caractères.") String newPassword
) {
}
