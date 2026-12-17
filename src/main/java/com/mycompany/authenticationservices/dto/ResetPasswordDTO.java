package com.mycompany.authenticationservices.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Signed-in user changes their password; the current one is required even with a valid token. */
public record ResetPasswordDTO(@NotBlank String currentPassword,
                               @NotBlank @Size(min = 8, message = "Password should have at least 8 characters") String newPassword) {}
