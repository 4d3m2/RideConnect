package com.example.RideConnect.application.dto.response;

import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record UserResponseDto(
    UUID id,
    String name,
    String lastname,
    LocalDate birthDate,
    int age, // Computed — not stored in DB
    Sex sex,
    String address,
    String email,
    String phone,
    String photo,
    boolean verified,
    boolean profileComplete,
    String cin,
    UserStatus status,
    Set<Role> roles,
    BigDecimal rating,

    // Role-specific — null when not applicable
    String licenseNumber, // Only present for ROLE_DRIVER
    BigDecimal salary, // Only present for ROLE_ADMIN — ⚠️ filter this at service level
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
