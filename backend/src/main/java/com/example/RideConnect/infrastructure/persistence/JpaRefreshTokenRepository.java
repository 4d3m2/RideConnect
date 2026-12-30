package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * JpaRefreshTokenRepository — the Spring Data implementation of the RefreshTokenRepository domain
 * port.
 *
 * <p>Same composition pattern as JpaUserRepository: - Implements our domain interface - Wraps the
 * package-private Spring Data interface - Injects LocalDateTime.now() for time-sensitive queries so
 * the service layer never has to deal with it
 *
 * <p>WHY inject now() here rather than in the service?
 *
 * <p>The service says WHAT it wants: "an active token with this tokenId". The repository says HOW
 * to get it: "WHERE revoked = false AND expiresAt > now()".
 *
 * <p>Time is a query implementation detail — it belongs here. If we ever need to test
 * time-sensitive behavior, we can inject a Clock bean and override it in tests. The service stays
 * completely time-agnostic.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class JpaRefreshTokenRepository implements RefreshTokenRepository {

  private final SpringDataRefreshTokenRepository springDataRepo;

  @Override
  public RefreshToken save(RefreshToken refreshToken) {
    // Flush the revoked predecessor before inserting its successor (V3 unique index).
    return springDataRepo.saveAndFlush(refreshToken);
  }

  @Override
  public Optional<RefreshToken> findByTokenId(String tokenId) {
    /*
     * Active tokens only — revoked and expired are excluded.
     * We pass now() here so the JPQL query can compare
     * expiresAt against it. The service just calls findByTokenId()
     * with no knowledge of how expiry is checked.
     */
    return springDataRepo.findActiveByTokenId(tokenId, LocalDateTime.now());
  }

  @Override
  public Optional<RefreshToken> findByTokenIdIncludingRevoked(String tokenId) {
    /*
     * Reuse detection path — must see revoked tokens.
     * Uses the simple derived findByTokenId() on SpringData
     * which has NO filters — returns whatever exists.
     */
    return springDataRepo.findByTokenId(tokenId);
  }

  @Override
  public int revokeFamily(UUID userId, String tokenId) {
    return springDataRepo.revokeFamily(userId, tokenId, LocalDateTime.now());
  }

  @Override
  public int revokeAllForUser(UUID userId) {
    /*
     * Single UPDATE — all active user sessions killed atomically.
     * Returns count for the caller to log:
     *   "AUTH_SECURITY_EVENT ALL_TOKENS_REVOKED userId=... count=3"
     */
    int count = springDataRepo.revokeAllByUserId(userId, LocalDateTime.now());
    log.debug(LogMessages.AUTH.REFRESH_TOKEN_BULK_REVOKE(userId, count));
    return count;
  }

  @Override
  public boolean hasActiveTokens(UUID userId) {
    return springDataRepo.existsActiveByUserId(userId, LocalDateTime.now());
  }

  @Override
  public long countActiveTokensByUser(UUID userId) {
    return springDataRepo.countActiveByUserId(userId, LocalDateTime.now());
  }

  @Override
  public int deleteExpiredAndRevokedBefore(LocalDateTime cutoff) {
    return springDataRepo.deleteOldInactiveTokens(cutoff, LocalDateTime.now());
  }
}
