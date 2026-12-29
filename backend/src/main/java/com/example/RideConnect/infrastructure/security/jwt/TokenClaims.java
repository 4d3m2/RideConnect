package com.example.RideConnect.infrastructure.security.jwt;

import java.util.UUID;

public record TokenClaims(UUID userId, String tokenId) {}
