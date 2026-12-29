package com.example.RideConnect.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * RefreshToken — represents one active session for one user.
 *
 * <p>Security model:
 *
 * <p>Each row = one device/session that has logged in. A user with 3 active sessions has 3 rows.
 *
 * <p>What we store and WHY:
 *
 * <p>tokenHash — SHA-256(rawToken), NOT the raw token itself. If this table is breached, attackers
 * get hashes. A hash cannot be used as a refresh token. They'd need the raw token which was only
 * ever in memory and sent to the client once.
 *
 * <p>tokenId — UUID that links this row to the JWT access token. The access token's payload
 * contains this tokenId. On logout, we find and revoke this row via tokenId. On refresh, we verify
 * the incoming token's tokenId matches what we stored — prevents token substitution.
 *
 * <p>revoked — false = active session, true = logged out / rotated. We keep revoked rows (don't
 * delete) for reuse detection. If someone presents a REVOKED token → reuse detected → nuclear
 * option: revoke ALL sessions for this user.
 *
 * <p>expiresAt — hard expiration enforced at the DB/application level, independent of the JWT
 * signature expiration. Defense in depth: even a valid JWT signature is rejected if this timestamp
 * has passed.
 *
 * <p>WHY not just use the JWT signature for expiration? JWT expiration is self-reported by the
 * token itself. If the signing secret leaks, an attacker can forge tokens with any expiration they
 * want. expiresAt here is server-side truth.
 */
@Entity
@Table(
    name = "refresh_tokens",
    indexes = {
      @Index(name = "idx_refresh_token_token_id", columnList = "tokenId", unique = true),
      @Index(name = "idx_refresh_token_user_id", columnList = "user_id"),
      @Index(name = "idx_refresh_token_expries_at", columnList = "expiresAt")
    })
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(updatable = false, nullable = false)
  private UUID id;

  // Relationship

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  /*
   * FetchType.LAZY — we rarely need the full User when working
   * with tokens. Lazy loading prevents an unnecessary JOIN on
   * every token lookup.
   */

  @Column(nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Column(nullable = false, unique = true, length = 36)
  private String tokenId;

  @Builder.Default
  @Column(nullable = false, updatable = false)
  private UUID familyId = UUID.randomUUID();

  @Column(nullable = false)
  @Builder.Default
  private boolean revoked = false;

  /*
   * false → this session is active, token can be used
   * true  → this session ended (logout, rotation, security event)
   *
   * We NEVER hard-delete revoked tokens immediately.
   * Revoked tokens are kept for reuse detection:
   *   Client presents a revoked token
   *   → someone is replaying a stolen/old token
   *   → nuclear option fires
   *
   * A scheduled cleanup job deletes rows where:
   *   revoked = true AND created_at < (now - 30 days)
   * We'll add this in the Redis/scheduling phase.
   */

  @Column(nullable = false, updatable = false)
  private LocalDateTime expiresAt;

  @CreatedDate
  @Column(updatable = false, nullable = false)
  private LocalDateTime createdAt;

  @Column private LocalDateTime revokedAt;

  // Domain methods

  public boolean isValid() {
    return !this.revoked && LocalDateTime.now().isBefore(this.expiresAt);
  }

  public void revoke() {
    this.revoked = true;
    this.revokedAt = LocalDateTime.now();
  }

  public boolean isExpired() {
    return !LocalDateTime.now().isBefore(this.expiresAt);
  }
}
