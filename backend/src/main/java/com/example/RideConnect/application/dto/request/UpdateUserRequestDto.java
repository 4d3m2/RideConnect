package com.example.RideConnect.application.dto.request;

import com.example.RideConnect.domain.enums.Sex;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Builder;

@Builder
public record UpdateUserRequestDto(
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters") String name,
    @Size(min = 2, max = 100, message = "Last name must be between 2 and 100 characters")
        String lastname,
    @Past(message = "Birth date must be in the past") LocalDate birthDate,
    Sex sex,
    @Size(max = 255) String address,
    @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$", message = "Phone must be a valid format")
        String phone,
    String photo,

    // Role-specific — still updatable (e.g., driver renews license)
    @Size(max = 50) String licenseNumber,
    @DecimalMin(value = "0.0", inclusive = false, message = "Salary must be positive")
        BigDecimal salary) {}
