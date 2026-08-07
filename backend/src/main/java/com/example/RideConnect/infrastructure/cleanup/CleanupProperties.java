package com.example.RideConnect.infrastructure.cleanup;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Type-safe binding for cleanup job configuration. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.cleanup")
public class CleanupProperties {

  private int retentionDays = 30;

  /** Cron expression for refresh token cleanup. Default: 3:00 AM daily. */
  private String refreshTokenCron = "0 0 3 * * *";

  /** Cron expression for password reset token cleanup. Default: 3:30 AM daily. */
  private String passwordResetTokenCron = "0 30 3 * * *";
}
