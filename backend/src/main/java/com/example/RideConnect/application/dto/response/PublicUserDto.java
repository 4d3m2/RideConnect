package com.example.RideConnect.application.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record PublicUserDto(UUID id, String name, String photo, BigDecimal rating) {}
