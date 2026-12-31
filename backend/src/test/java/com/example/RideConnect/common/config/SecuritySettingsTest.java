package com.example.RideConnect.common.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.application.port.*;
import com.example.RideConnect.application.service.TokenCleanupService;
import com.example.RideConnect.infrastructure.cleanup.CleanupProperties;
import com.example.RideConnect.infrastructure.security.jwt.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.env.MockEnvironment;

@ExtendWith(OutputCaptureExtension.class)
class SecuritySettingsTest {
  @Test
  void credentialsFailBeforeClientStartupWithoutEchoingValues() {
    String value = "synthetic-access-value".repeat(2);
    var settings =
        new MockEnvironment()
            .withProperty("app.jwt.access-secret", value)
            .withProperty("app.mail-key", "independent".repeat(4))
            .withProperty("spring.datasource.password", "test")
            .withProperty("spring.data.redis.password", "test")
            .withProperty("spring.mail.password", "test");
    settings.setActiveProfiles("local-no-google");
    var check = RuntimeSettings.requireCredentials(settings);
    for (String invalid : java.util.List.of(value, "short")) {
      settings.setProperty("app.jwt.refresh-secret", invalid);
      assertThatThrownBy(() -> check.postProcessBeanFactory(null))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageNotContaining(invalid);
    }
    settings.setProperty("app.jwt.refresh-secret", "different".repeat(4));
    check.postProcessBeanFactory(null);
    settings.setProperty("app.mail-key", value);
    assertThatThrownBy(() -> check.postProcessBeanFactory(null)).hasMessageNotContaining(value);
  }

  @Test
  void acceptsOnlyOurSignedTokenFormatAndPurpose() {
    var keys = new JwtProperties();
    keys.setAccessSecret("synthetic-access".repeat(3));
    keys.setRefreshSecret("synthetic-refresh".repeat(3));
    var service = new JwtService(keys);
    var id = java.util.UUID.randomUUID();
    var token = service.generateRefreshToken(id, "synthetic");
    assertThat(service.verifyRefreshToken(token).userId()).isEqualTo(id);
    assertThatThrownBy(() -> service.verifyAccessToken(token))
        .isInstanceOf(io.jsonwebtoken.JwtException.class);
    for (String input : java.util.List.of("one.two.three.four.five", "a.b." + "x".repeat(2048))) {
      assertThatThrownBy(() -> service.verifyRefreshToken(input))
          .hasMessage("Expected compact signed token");
    }
  }

  @Test
  void cleanupLogsOnlyFailureType(CapturedOutput logs) {
    var refresh = mock(RefreshTokenRepository.class);
    var resets = mock(PasswordResetTokenRepository.class);
    var failure = new IllegalStateException("synthetic-sensitive-marker");
    when(refresh.deleteExpiredAndRevokedBefore(any())).thenThrow(failure);
    when(resets.deleteExpiredAndUsedBefore(any())).thenThrow(failure);
    var jobs = new TokenCleanupService(refresh, resets, new CleanupProperties());
    SchedulingConfig.reportFailure(failure);
    jobs.cleanupRefreshTokens();
    jobs.cleanupPasswordResetTokens();
    assertThat(logs.getAll())
        .contains("SCHEDULED_TASK_ERROR", "CLEANUP_JOB_FAILED", "IllegalStateException")
        .doesNotContain(failure.getMessage());
  }
}
