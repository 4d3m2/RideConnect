package com.example.RideConnect.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDto(
    @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid format")
        @jakarta.validation.constraints.Size(max = 254)
        String email,
    @NotBlank(message = "Password is required") @jakarta.validation.constraints.Size(max = 256)
        String password) {}
