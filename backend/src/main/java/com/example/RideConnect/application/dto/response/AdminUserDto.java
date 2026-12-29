package com.example.RideConnect.application.dto.response;

import com.example.RideConnect.domain.enums.UserStatus;
import java.util.UUID;

public record AdminUserDto(
    UUID id,
    String name,
    String lastname,
    String email,
    boolean verified,
    boolean profileComplete,
    UserStatus status,
    String licenseNumber) {}
