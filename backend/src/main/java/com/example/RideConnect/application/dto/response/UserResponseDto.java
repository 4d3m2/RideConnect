package com.example.RideConnect.application.dto.response;

import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Owner view for login, refresh and self-service. */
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
    UserStatus status,
    BigDecimal rating,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
