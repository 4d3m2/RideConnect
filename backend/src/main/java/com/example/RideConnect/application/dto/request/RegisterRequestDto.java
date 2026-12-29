package com.example.RideConnect.application.dto.request;

import com.example.RideConnect.domain.enums.Sex;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import lombok.Builder;

@Builder
public record RegisterRequestDto(
    @NotBlank(message = "Name is required") @Size(min = 2, max = 100) String name,
    @NotBlank(message = "Last name is required") @Size(min = 2, max = 100) String lastname,
    @NotNull(message = "Birth date is required") @Past(message = "Birth date must be in the past")
        LocalDate birthDate,
    @NotNull(message = "Sex is required") Sex sex,
    @NotBlank(message = "CIN is required")
        @Pattern(regexp = "^[0-9]{8}$", message = "CIN must be exactly 8 digits")
        String cin,
    @Size(max = 255) String address,
    @NotBlank(message = "Email is required") @Email(message = "Email must be a valid format")
        String email,
    @NotBlank(message = "Phone is required") @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$")
        String phone,
    @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$",
            message = "Password must contain uppercase, lowercase, and a digit")
        String password,
    @Size(max = 500) String photo)
    implements AccountWrite {}
