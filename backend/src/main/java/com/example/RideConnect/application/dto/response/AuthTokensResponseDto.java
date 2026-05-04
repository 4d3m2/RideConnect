package com.example.RideConnect.application.dto.response;

public record AuthTokensResponseDto(
    String accessToken,
    String refreshToken,
    String tokenType, // Always "Bearer"
    long expiresIn) {
  public static AuthTokensResponseDto of(
      String accessToken, String refreshToken, long accessTokenTtlMs) {
    return new AuthTokensResponseDto(
        accessToken, refreshToken, "Bearer", accessTokenTtlMs / 1000 // ms -> seconds
        );
  }
}
