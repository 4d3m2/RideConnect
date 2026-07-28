package com.example.RideConnect.infrastructure.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Type-safe binding for email configuration.
 *
 * <p>Same pattern as JwtProperties and CleanupProperties — one class, all related config, IDE
 * autocomplete in application.yml.
 *
 * <p>All URLs are frontend URLs — the backend never links to itself. Frontend reads the token from
 * the URL query param and calls the API.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.email")
public class EmailProperties {

  private String from;

  private String fromName;

  /**
   * Frontend verification page URL. Token is appended as: verificationUrl + "?token=" + rawToken
   * Example: http://localhost:3000/verify-email?token=550e8400-...
   */
  private String verificationUrl;

  /** Frontend password reset page URL. Token is appended as: resetUrl + "?token=" + rawToken */
  private String resetUrl;
}
