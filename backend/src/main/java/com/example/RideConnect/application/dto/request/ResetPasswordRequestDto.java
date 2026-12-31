package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Reset password using a token from the reset email. Unauthenticated — the token IS the proof of
 * identity.
 */
public record ResetPasswordRequestDto(
    @NotBlank(message = "Reset token is required") @Size(max = 128) String token,
    @NotBlank(message = "New password is required")
        @com.example.RideConnect.common.validation.ValidPassword
        String newPassword) {}
