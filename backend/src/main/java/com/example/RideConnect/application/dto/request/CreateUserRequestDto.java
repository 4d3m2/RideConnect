package com.example.RideConnect.application.dto.request;

import com.example.RideConnect.common.validation.ValidPassword;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import lombok.Builder;

/**
 * DTO for creating a new user.
 *
 * <p>Validation strategy: - DTO validates FORMAT (is this a valid email shape? is name non-empty?)
 * - Domain validates RULES (does a driver have a license? is salary positive?) - These two levels
 * are complementary, not redundant.
 */
@Builder // Useful in tests: CreateUserRequestDto.builder().email("x@y.com").build()
public record CreateUserRequestDto(

    // ─── Personal Info ────────────────────────────────────────────

    @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,
    @NotBlank(message = "Last name is required")
        @Size(min = 2, max = 100, message = "Last name must be between 2 and 100 characters")
        String lastname,
    @NotNull(message = "Birth date is required") @Past(message = "Birth date must be in the past")
        LocalDate birthDate,
    @NotNull(message = "Sex is required") Sex sex,
    @NotBlank(message = "CIN is required")
        @Pattern(regexp = "^[0-9]{8}$", message = "CIN must be exactly 8 digits")
        String cin,
    @Size(max = 255, message = "Address must not exceed 255 characters") String address,

    // ─── Contact ──────────────────────────────────────────────────

    @NotBlank(message = "Email is required") @Email(message = "Email must be a valid format")
        String email,
    @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$", message = "Phone must be a valid format")
        String phone,

    // ─── Security ─────────────────────────────────────────────────

    @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @ValidPassword
        String password,

    // ─── Role Assignment ──────────────────────────────────────────

    @NotEmpty(message = "At least one role must be assigned") Set<Role> roles,

    // ─── Role-Specific Fields (conditionally required) ────────────

    /*
     * These fields are optional at the DTO level.
     * Domain validation (user.validate()) enforces them
     * when the corresponding role is present.
     *
     * This is the intentional split:
     *   DTO  → "is this field a valid string if provided?"
     *   Domain → "is this field REQUIRED given this user's role?"
     */
    @Size(max = 50, message = "License number must not exceed 50 characters") String licenseNumber,
    @DecimalMin(value = "0.0", inclusive = false, message = "Salary must be positive")
        BigDecimal salary,
    String photo) {}
