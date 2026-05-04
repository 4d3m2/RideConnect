package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Change password for an authenticated LOCAL user.
 *
 * <p>Requires current password — proves it's really the account owner and not someone who found an
 * unlocked device with an active session.
 *
 * <p>WHY require current password when they're already authenticated? A stolen session token (e.g.,
 * XSS) gives an attacker access. Requiring the current password means the attacker also needs the
 * password — adding a second factor to the sensitive operation. This is standard practice (GitHub,
 * Google both require it).
 */
public record ChangePasswordRequestDto(
    @NotBlank(message = "Current password is required") String currentPassword,
    @NotBlank(message = "New password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$",
            message = "Password must contain uppercase, lowercase, and a digit")
        String newPassword) {}
