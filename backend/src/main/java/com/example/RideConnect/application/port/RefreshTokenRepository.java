package com.example.RideConnect.application.port;

import com.example.RideConnect.domain.entity.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * RefreshTokenRepository — the domain's contract for refresh token persistence.
 *
 * <p>Designed around the security operations the auth system needs, not around generic CRUD.
 *
 * <p>Key design decisions:
 *
 * <p>1. findByTokenId vs findById: We never expose our internal DB UUID (id) in JWTs. JWTs carry
 * the tokenId (a separate UUID we generate). All lookups during auth flow use tokenId — not the DB
 * id.
 *
 * <p>2. findByTokenIdIncludingRevoked vs findByTokenId: Normal lookups filter out revoked tokens
 * (they're dead). Reuse detection NEEDS to see revoked tokens — that's the signal. Two methods with
 * explicit names prevent accidental wrong usage.
 *
 * <p>3. revokeAllForUser — one method, one query: Nuclear option. Called during: reuse detection,
 * password change, logout-all. Must be a single UPDATE query, not N individual saves.
 *
 * <p>4. No delete methods exposed: We never hard-delete tokens in the auth flow. Deletion only
 * happens in scheduled cleanup jobs (future step). Keeping delete out of this interface prevents
 * accidental misuse.
 */
public interface RefreshTokenRepository {

  RefreshToken save(RefreshToken refreshToken);

  Optional<RefreshToken> findByTokenId(String tokenId);

  /**
   * Finds a token by tokenId regardless of revocation status.
   *
   * <p>Returns empty ONLY if no token with this tokenId exists at all. Returns the token whether it
   * is active OR revoked.
   *
   * <p>Called by: AuthService.refresh() — reuse detection requires seeing revoked tokens. A revoked
   * token in the response means someone is replaying an old token → nuclear option fires.
   *
   * <p>WHY a separate method and not a flag parameter?
   *
   * <p>findByTokenId(String tokenId, boolean includeRevoked) works, but boolean parameters are
   * "boolean traps" — at the call site: findByTokenId(tokenId, true) ← what does true mean?
   *
   * <p>Two clearly named methods are unambiguous: findByTokenId() → I only want active tokens
   * findByTokenIdIncludingRevoked() → I'm doing reuse detection
   */
  Optional<RefreshToken> findByTokenIdIncludingRevoked(String tokenId);

  /**
   * Revokes ALL active tokens for a user in a single DB operation.
   *
   * <p>This is the "nuclear option" — called when: 1. Token reuse is detected (likely theft) 2.
   * User changes their password 3. Admin suspends the user 4. Future: user clicks "logout
   * everywhere"
   *
   * @return number of tokens revoked (useful for logging)
   */
  int revokeAllForUser(UUID userID);

  /**
   * Checks whether a user has any active (non-revoked, non-expired) sessions.
   *
   * <p>Used by: future "active sessions" admin endpoint. Not used in the core auth flow — included
   * for completeness.
   */
  boolean hasActiveTokens(UUID userId);

  /**
   * Counts active sessions for a user.
   *
   * <p>Used for: - Enforcing max concurrent sessions (e.g., max 5 devices) - Admin dashboard: "this
   * user has 3 active sessions"
   *
   * <p>We don't enforce a session limit now, but the method is cheap to add and expensive to
   * retrofit later.
   */
  long countActiveTokensByUser(UUID userId);

  /**
   * Deletes expired AND revoked tokens older than the given cutoff.
   *
   * <p>Called by: scheduled cleanup job (future Redis/scheduling step). Prevents the refresh_tokens
   * table from growing indefinitely.
   *
   * @return number of rows deleted (for cleanup job logging)
   */
  int deleteExpiredAndRevokedBefore(LocalDateTime cutoff);
}
