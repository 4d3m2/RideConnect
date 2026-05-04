package com.example.RideConnect.application.dto.response;

/**
 * Generic message response for operations that produce no data. Examples: registration success,
 * logout, password reset request.
 *
 * <p>WHY a record instead of just returning String? Consistent JSON shape: { "message": "..." } A
 * raw String response would be: "check your email" which is valid JSON but looks wrong to most
 * clients.
 */
public record MessageResponseDto(String message) {
  public static MessageResponseDto of(String message) {
    return new MessageResponseDto(message);
  }
}
