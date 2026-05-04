package com.example.RideConnect.application.port;

import com.example.RideConnect.domain.entity.PasswordResetToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * PasswordResetTokenRepository — domain contract for reset token persistence.
 *
 * <p>Same design philosophy as RefreshTokenRepository: - Method names reflect security intent, not
 * SQL operations - findByHash vs findByHashIncludingUsed mirrors the refresh token pattern - No
 * delete exposed — only cleanup via scheduled job
 */
public interface PasswordResetTokenRepository {

  PasswordResetToken save(PasswordResetToken token);

  /**
   * Finds a valid (non-used, non-expired) token by its hash. Used by: resetPassword() — normal
   * consumption path.
   */
  Optional<PasswordResetToken> findValidByHash(String tokenHash);

  /**
   * Finds a token by hash regardless of used/expired state.
   *
   * <p>Used by: resetPassword() reuse detection. A used token in the result → someone is replaying
   * → nuclear option.
   */
  Optional<PasswordResetToken> findByHashIncludingUsed(String tokenHash);

  /**
   * Counts active (non-used, non-expired) reset tokens for a user.
   *
   * <p>Used to rate-limit reset requests: "User already has 3 pending reset tokens — don't send
   * another." Prevents email flooding attacks.
   */
  long countActiveTokensByUser(UUID userId);

  /** Cleanup — delete old used/expired tokens. Called by scheduled job. */
  int deleteExpiredAndUsedBefore(LocalDateTime cutoff);
}
