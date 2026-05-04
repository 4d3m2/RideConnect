package com.example.RideConnect.infrastructure.security.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

  // Secret key for signing access tokens. Loaded from JWT_ACCESS_SECRET environment variable.
  private String accessSecret;

  // Secret key for signing refresh tokens. Loaded from JWT_REFRESH_SECRET environment variable.
  private String refreshSecret;

  // Access token Time To Live (15 min)
  private long accessTokenTtl = 900_000L;

  // Refresh token Time To Live (7 days)
  private long refreshTokenTtl = 604_800_000L;
}
