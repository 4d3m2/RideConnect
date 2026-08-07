package com.example.RideConnect.infrastructure.email;

import java.time.LocalDateTime;
import java.util.UUID;

public record EmailJob(
    UUID id,
    EmailJobType type,
    String to,
    String name,
    String token,
    String userId,
    int retryCount,
    LocalDateTime createdAt) {
  public static EmailJob verification(String to, String name, String token, UUID userId) {
    return new EmailJob(
        UUID.randomUUID(),
        EmailJobType.VERIFICATION,
        to,
        name,
        token,
        userId.toString(),
        0,
        LocalDateTime.now());
  }

  public static EmailJob passwordReset(String to, String name, String token) {
    return new EmailJob(
        UUID.randomUUID(),
        EmailJobType.PASSWORD_RESET,
        to,
        name,
        token,
        null,
        0,
        LocalDateTime.now());
  }

  public EmailJob withNextRetry() {
    return new EmailJob(id, type, to, name, token, userId, retryCount + 1, createdAt);
  }

  public boolean hasExceededMaxRetries(int maxRetries) {
    return retryCount >= maxRetries;
  }
}
