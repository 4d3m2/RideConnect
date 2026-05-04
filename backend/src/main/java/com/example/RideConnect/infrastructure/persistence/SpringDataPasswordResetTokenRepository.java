package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.domain.entity.PasswordResetToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Package-private — only JpaPasswordResetTokenRepository uses this. */
interface SpringDataPasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

  /** Find a token that exists, is not used, and has not expired. The safe consumption path. */
  @Query(
      """
        SELECT prt FROM PasswordResetToken prt
        WHERE prt.tokenHash = :tokenHash
          AND prt.used = false
          AND prt.expiresAt > :now
        """)
  Optional<PasswordResetToken> findValidByTokenHash(
      @Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);

  /** Find by hash with no filters — for reuse detection. Returns used and expired tokens too. */
  Optional<PasswordResetToken> findByTokenHash(String tokenHash);

  /** Count active tokens for rate limiting. */
  @Query(
      """
        SELECT COUNT(prt) FROM PasswordResetToken prt
        WHERE prt.user.id = :userId
          AND prt.used = false
          AND prt.expiresAt > :now
        """)
  long countActiveByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

  /** Cleanup: delete old inactive tokens. */
  @Modifying(clearAutomatically = true)
  @Query(
      """
        DELETE FROM PasswordResetToken prt
        WHERE prt.createdAt < :cutoff
          AND (prt.used = true OR prt.expiresAt < :now)
        """)
  int deleteOldInactiveTokens(
      @Param("cutoff") LocalDateTime cutoff, @Param("now") LocalDateTime now);
}
