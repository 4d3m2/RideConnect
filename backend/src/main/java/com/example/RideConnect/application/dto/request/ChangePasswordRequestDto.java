package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.NotBlank;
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
    @NotBlank(message = "Current password is required") @Size(max = 256) String currentPassword,
    @NotBlank(message = "New password is required")
        @com.example.RideConnect.common.validation.ValidPassword
        String newPassword) {}
