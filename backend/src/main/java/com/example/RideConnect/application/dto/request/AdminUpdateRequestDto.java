package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminUpdateRequestDto(@NotBlank @Size(max = 50) String licenseNumber)
    implements AccountWrite {}
