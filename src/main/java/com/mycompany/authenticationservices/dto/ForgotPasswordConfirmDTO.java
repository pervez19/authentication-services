package com.mycompany.authenticationservices.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Second step of "forgot password": the token from the email + the new password. */
public record ForgotPasswordConfirmDTO(@NotBlank String token,
                                       @NotBlank @Size(min = 8, message = "Password should have at least 8 characters") String newPassword) {}
