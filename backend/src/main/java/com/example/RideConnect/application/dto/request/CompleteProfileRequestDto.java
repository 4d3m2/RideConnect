package com.example.RideConnect.application.dto.request;

import com.example.RideConnect.domain.enums.Sex;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import lombok.Builder;

/**
 * Fields required to complete an OAuth2 user's profile.
 *
 * <p>These are exactly the fields Google/GitHub cannot provide: - cin → national ID — provider
 * doesn't know this - phone → personal number — not in OAuth2 scope - birthDate → age — not in
 * basic OAuth2 scope - sex → not in OAuth2 scope
 *
 * <p>Address is optional — useful but not blocking for core features.
 *
 * <p>Design: all fields are required here (no optionals). This is the ONE TIME the user fills these
 * in. We validate strictly — partial completion is not accepted. The user either completes the
 * profile fully or stays incomplete.
 */
@Builder
public record CompleteProfileRequestDto(
    @NotBlank(message = "CIN is required")
        @Pattern(regexp = "^[0-9]{8}$", message = "CIN must be exactly 8 digits")
        String cin,
    @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$", message = "Phone must be a valid format")
        String phone,
    @NotNull(message = "Birth date is required") @Past(message = "Birth date must be in the past")
        LocalDate birthDate,
    @NotNull(message = "Sex is required") Sex sex,

    // Optional — doesn't block completion
    @Size(max = 255) String address)
    implements AccountWrite {}
