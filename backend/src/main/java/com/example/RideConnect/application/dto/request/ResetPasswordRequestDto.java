package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Reset password using a token from the reset email. Unauthenticated — the token IS the proof of
 * identity.
 */
public record ResetPasswordRequestDto(
    @NotBlank(message = "Reset token is required") String token,
    @NotBlank(message = "New password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$",
            message = "Password must contain uppercase, lowercase, and a digit")
        String newPassword) {}
