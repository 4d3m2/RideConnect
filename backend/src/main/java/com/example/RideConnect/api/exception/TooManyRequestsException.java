package com.example.RideConnect.api.exception;

/**
 * Thrown when a rate limit is exceeded. Maps to HTTP 429 Too Many Requests via
 * GlobalExceptionHandler.
 *
 * <p>retryAfterSeconds: how long the client should wait before retrying. Populated from the Redis
 * TTL on the rate limit key. Included in the Retry-After response header.
 */
public class TooManyRequestsException extends RuntimeException {

  private final long retryAfterSeconds;

  public TooManyRequestsException(String message, long retryAfterSeconds) {
    super(message);
    this.retryAfterSeconds = retryAfterSeconds;
  }

  public long getRetryAfterSeconds() {
    return retryAfterSeconds;
  }
}
