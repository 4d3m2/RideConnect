package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.domain.entity.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * SpringDataRefreshTokenRepository — package-private Spring Data interface.
 *
 * <p>Visible only to JpaRefreshTokenRepository in this package. Nothing outside the persistence
 * layer knows Spring Data JPA exists.
 */
interface SpringDataRefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

  /**
   * Finds a token by tokenId that is NOT revoked AND not yet expired.
   *
   * <p>WHY @Query instead of derived method name?
   *
   * <p>The derived equivalent would be: findByTokenIdAndRevokedFalseAndExpiresAtAfter(String,
   * LocalDateTime)
   *
   * <p>That name is longer than the query, unreadable, and requires passing LocalDateTime.now() at
   * every call site — putting infrastructure logic in the service layer. @Query encapsulates both
   * conditions cleanly.
   */
  @Query(
      """
        SELECT rt FROM RefreshToken rt
        WHERE rt.tokenId = :tokenId
          AND rt.revoked = false
          AND rt.expiresAt > :now
        """)
  Optional<RefreshToken> findActiveByTokenId(
      @Param("tokenId") String tokenId, @Param("now") LocalDateTime now);

  /**
   * Finds a token by tokenId regardless of revocation or expiry. Used exclusively for reuse
   * detection.
   */
  Optional<RefreshToken> findByTokenId(String tokenId);

  @Modifying
  @Query(
      """
    update RefreshToken r set r.revoked=true, r.revokedAt=:now
    where r.user.id=:userId and not r.revoked and r.familyId=(
    select t.familyId from RefreshToken t where t.tokenId=:tokenId and t.user.id=:userId)
    """)
  int revokeFamily(
      @Param("userId") UUID userId,
      @Param("tokenId") String tokenId,
      @Param("now") LocalDateTime now);

  /**
   * Bulk revocation — single UPDATE for all active user tokens. @Modifying tells Spring Data this
   * query mutates data. clearAutomatically = true — clears the first-level cache after the UPDATE
   * so subsequent reads reflect the new revoked state.
   *
   * <p>WHY clearAutomatically matters: Without it, Hibernate's L1 cache still holds the old
   * (revoked=false) entities in memory. A read after this UPDATE would return stale data from cache
   * instead of hitting the DB. With clearAutomatically, the cache is flushed — next read hits the
   * DB and sees revoked=true.
   *
   * <p>Returns the count of updated rows for logging purposes.
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      """
        UPDATE RefreshToken rt
        SET rt.revoked = true,
            rt.revokedAt = :now
        WHERE rt.user.id = :userId
          AND rt.revoked = false
        """)
  int revokeAllByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

  /** Checks for any active sessions for a user. Active = not revoked AND not expired. */
  @Query(
      """
        SELECT COUNT(rt) > 0 FROM RefreshToken rt
        WHERE rt.user.id = :userId
          AND rt.revoked = false
          AND rt.expiresAt > :now
        """)
  boolean existsActiveByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

  /** Counts active sessions for a user. */
  @Query(
      """
        SELECT COUNT(rt) FROM RefreshToken rt
        WHERE rt.user.id = :userId
          AND rt.revoked = false
          AND rt.expiresAt > :now
        """)
  long countActiveByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

  /**
   * Deletes tokens that are both expired/revoked AND older than cutoff.
   *
   * <p>WHY both conditions?
   *
   * <p>We want to keep recent revoked tokens for forensics and audit. A token revoked 2 minutes ago
   * might still be relevant to a live security investigation (reuse detection).
   *
   * <p>We only purge tokens that are BOTH inactive (revoked or expired) AND old enough that they're
   * no longer forensically useful.
   *
   * <p>Typical cutoff: LocalDateTime.now().minusDays(30)
   */
  @Modifying(clearAutomatically = true)
  @Query(
      """
        DELETE FROM RefreshToken rt
        WHERE rt.createdAt < :cutoff
          AND (rt.revoked = true OR rt.expiresAt < :now)
        """)
  int deleteOldInactiveTokens(
      @Param("cutoff") LocalDateTime cutoff, @Param("now") LocalDateTime now);
}
