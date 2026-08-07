package com.example.RideConnect.application.service;

import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.infrastructure.cleanup.CleanupProperties;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * TokenCleanupService — scheduled maintenance jobs for token tables.
 *
 * <p>Design principles:
 *
 * <p>1. IDEMPOTENT — running the same job twice produces the same DB state. Double-firing (clock
 * skew, restart during job) causes no harm.
 *
 * <p>2. FAULT-TOLERANT — a failed job logs the error and lets the next scheduled run try again. It
 * does NOT throw to the caller because there is no caller — scheduled jobs have no return value or
 * exception handler above them (except our SchedulingConfig error handler).
 *
 * <p>3. OBSERVABLE — every run logs start, result, and duration. In production: these logs tell you
 * cleanup is healthy. Absence of logs tells you the scheduler stopped — actionable signal.
 *
 * <p>4. RETENTION-AWARE — we never delete data that's still within the retention window, even if
 * it's revoked/expired. Recent security events are forensically useful.
 *
 * <p>Cron schedule: configured in application.yml, not hardcoded. → Operations team can adjust
 * schedule without redeployment. → Different schedules for dev/staging/prod via env vars.
 *
 * <p>WHY @Transactional(readOnly = false) explicitly? These jobs perform DELETE operations — they
 * must not run as read-only transactions. While @Transactional defaults to read-write, being
 * explicit signals intent clearly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenCleanupService {

  private final RefreshTokenRepository refreshTokenRepository;
  private final PasswordResetTokenRepository passwordResetTokenRepository;
  private final CleanupProperties cleanupProperties;

  // ═══════════════════════════════════════════════════════════════
  // REFRESH TOKEN CLEANUP
  // ═══════════════════════════════════════════════════════════════

  /**
   * Deletes expired and revoked refresh tokens older than the retention window.
   *
   * <p>Retention logic: DELETE WHERE (revoked = true OR expiresAt < now) AND createdAt < (now -
   * retentionDays)
   *
   * <p>WHY keep revoked tokens for retentionDays? A token revoked 5 minutes ago might be involved
   * in an active security investigation (reuse detection just fired). A token revoked 31 days ago
   * is never going to be relevant again.
   *
   * <p>Schedule: configurable via app.cleanup.refresh-token-cron Default: 3:00 AM daily @Scheduled
   * with fixedDelayString vs cron: fixedDelay: "run X ms after the last run finished" → variable
   * real-world schedule, drifts over time cron: "run at this exact wall-clock time" → predictable,
   * same time every day → correct for maintenance windows We use cron — maintenance windows are
   * predictable load.
   */
  @Scheduled(cron = "${app.cleanup.refresh-token-cron:0 0 3 * * *}")
  @Transactional
  public void cleanupRefreshTokens() {
    String jobName = "REFRESH_TOKEN_CLEANUP";
    log.info(LogMessages.CLEANUP.JOB_START(jobName));
    long startMs = System.currentTimeMillis();

    try {
      LocalDateTime cutoff = LocalDateTime.now().minusDays(cleanupProperties.getRetentionDays());
      /*
       * cutoff = now - 30 days (default)
       * Only tokens OLDER than this are eligible for deletion.
       * Tokens created within the last 30 days are kept
       * regardless of revocation/expiry status.
       */

      int deleted = refreshTokenRepository.deleteExpiredAndRevokedBefore(cutoff);

      long durationMs = System.currentTimeMillis() - startMs;
      log.info(LogMessages.CLEANUP.JOB_SUCCESS(jobName, deleted, durationMs));

      if (deleted == 0) {
        log.debug(LogMessages.CLEANUP.NOTHING_TO_DELETE(jobName));
        /*
         * Logging nothing-to-delete at DEBUG (not INFO).
         * In steady state, many cleanup runs delete 0 rows.
         * INFO would create noise in production logs.
         * DEBUG is visible when troubleshooting, silent otherwise.
         */
      }

    } catch (Exception ex) {
      /*
       * Catch ALL exceptions — we cannot let them propagate.
       *
       * If this method throws, Spring's TaskScheduler catches it
       * via our SchedulingConfig error handler. The job is NOT
       * rescheduled until its next cron trigger.
       *
       * For a daily job: one failure means the next run is tomorrow.
       * That's acceptable for cleanup — 24 hours of stale data
       * is not a correctness problem.
       *
       * We log at ERROR so the ops team sees it in monitoring.
       */
      long durationMs = System.currentTimeMillis() - startMs;
      log.error(LogMessages.CLEANUP.JOB_FAILED(jobName, durationMs, ex.getMessage()), ex);
      /*
       * WHY log ex as the last argument?
       * SLF4J treats the last Throwable argument specially:
       * it appends the full stack trace to the log line.
       * This is critical for diagnosing WHICH exception occurred.
       */
    }
  }

  // PASSWORD RESET TOKEN CLEANUP

  /**
   * Deletes used and expired password reset tokens older than the retention window.
   *
   * <p>Retention logic: DELETE WHERE (used = true OR expiresAt < now) AND createdAt < (now -
   * retentionDays)
   *
   * <p>WHY keep used tokens? Used token reuse detection: if someone replays a used reset token, we
   * need the row to exist to detect the reuse and fire the nuclear option. After 30 days, replaying
   * a used reset token is not a credible attack.
   *
   * <p>Schedule: configurable via app.cleanup.password-reset-token-cron Default: 3:30 AM daily
   * (staggered from refresh token job)
   */
  @Scheduled(cron = "${app.cleanup.password-reset-token-cron:0 30 3 * * *}")
  @Transactional
  public void cleanupPasswordResetTokens() {
    String jobName = "PASSWORD_RESET_TOKEN_CLEANUP";
    log.info(LogMessages.CLEANUP.JOB_START(jobName));
    long startMs = System.currentTimeMillis();

    try {
      LocalDateTime cutoff = LocalDateTime.now().minusDays(cleanupProperties.getRetentionDays());

      int deleted = passwordResetTokenRepository.deleteExpiredAndUsedBefore(cutoff);

      long durationMs = System.currentTimeMillis() - startMs;
      log.info(LogMessages.CLEANUP.JOB_SUCCESS(jobName, deleted, durationMs));

      if (deleted == 0) {
        log.debug(LogMessages.CLEANUP.NOTHING_TO_DELETE(jobName));
      }

    } catch (Exception ex) {
      long durationMs = System.currentTimeMillis() - startMs;
      log.error(LogMessages.CLEANUP.JOB_FAILED(jobName, durationMs, ex.getMessage()), ex);
    }
  }

  // MANUAL TRIGGER (Admin use)

  /**
   * Runs both cleanup jobs immediately.
   *
   * <p>Use cases: - Admin dashboard: "Run cleanup now" - Post-incident: large number of revocations
   * just happened, don't want to wait until 3 AM - Development: trigger cleanup without waiting for
   * cron
   *
   * <p>NOT exposed as a public endpoint directly — this method is called from an admin-only
   * controller endpoint (added below). The admin controller handles authorization.
   *
   * @return summary of what was cleaned
   */
  @Transactional
  public CleanupSummary runAllCleanupNow() {
    log.info(LogMessages.CLEANUP.MANUAL_START());
    long startMs = System.currentTimeMillis();

    LocalDateTime cutoff = LocalDateTime.now().minusDays(cleanupProperties.getRetentionDays());

    int refreshDeleted = refreshTokenRepository.deleteExpiredAndRevokedBefore(cutoff);
    int resetTokensDeleted = passwordResetTokenRepository.deleteExpiredAndUsedBefore(cutoff);

    long durationMs = System.currentTimeMillis() - startMs;

    log.info(LogMessages.CLEANUP.MANUAL_SUCCESS(refreshDeleted, resetTokensDeleted, durationMs));

    return new CleanupSummary(refreshDeleted, resetTokensDeleted, durationMs);
  }

  /** Summary record returned by manual cleanup trigger. Used by the admin endpoint response. */
  public record CleanupSummary(
      int refreshTokensDeleted, int passwordResetTokensDeleted, long durationMs) {}
}
