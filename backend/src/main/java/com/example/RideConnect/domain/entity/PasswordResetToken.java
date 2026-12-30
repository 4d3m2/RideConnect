package com.example.RideConnect.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * PasswordResetToken — represents one password reset request.
 *
 * <p>Security model mirrors RefreshToken: - Store the HASH of the token, never the raw token - Mark
 * as USED after consumption, don't delete - Reuse detection: used token presented again → nuclear
 * option
 *
 * <p>Lifecycle: CREATED → user requested reset, email sent with raw token USED → user successfully
 * reset their password EXPIRED → expiresAt passed without being used (TTL: 1 hour)
 *
 * <p>WHY a separate entity instead of fields on User?
 *
 * <p>A user can request multiple resets (they lost the first email). With fields on User, the
 * second request overwrites the first. With a separate table, all outstanding tokens exist
 * simultaneously. Only the most recent valid one will work — others expire naturally.
 *
 * <p>Also: this table gives you an audit trail of reset requests per user, useful for detecting
 * account takeover attempts.
 */
@Entity
@Table(
    name = "password_reset_tokens",
    indexes = {
      // Primary lookup: find token by its hash during reset flow
      @Index(name = "idx_prt_token_hash", columnList = "tokenHash", unique = true),
      // Find all tokens for a user — audit + cleanup
      @Index(name = "idx_prt_user_id", columnList = "user_id"),
      // Cleanup job: find expired tokens
      @Index(name = "idx_prt_expires_at", columnList = "expiresAt")
    })
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetToken {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(updatable = false, nullable = false)
  private UUID id;

  // RELATIONSHIP
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  // TOKEN IDENTITY
  @Column(nullable = false, unique = true, length = 64)
  private String tokenHash;

  /*
   * SHA-256(rawToken) — 64 hex characters.
   * Same hashing strategy as RefreshToken.
   * DB breach → attacker gets hashes, not usable tokens.
   */

  // LIFECYCLE STATE
  @Column(nullable = false)
  @Builder.Default
  private boolean used = false;

  /*
   * false → token is available (not yet used or expired)
   * true  → password was reset using this token
   *
   * WHY keep used tokens?
   * Reuse detection: if a used token is presented again,
   * someone is replaying a token — possible account takeover.
   * Nuclear option: revoke all sessions for this user.
   *
   * Cleanup job removes rows where:
   *   used = true AND created_at < (now - 30 days)
   */

  @Column(nullable = false, updatable = false)
  private LocalDateTime expiresAt;

  /*
   * Server-side expiration: 1 hour from creation.
   * Short TTL reduces the window for:
   *   - Email interception attacks
   *   - Forgotten reset links being exploited later
   */

  // AUDITING
  @Column private LocalDateTime usedAt; // Populated when used = true. Audit trail.

  @CreatedDate
  @Column(updatable = false, nullable = false)
  private LocalDateTime createdAt;

  // DOMAIN METHODS
  /**
   * Is this token currently valid for use? Both conditions must hold — an unexpired but used token
   * is invalid.
   */
  public boolean isValid() {
    return !this.used && LocalDateTime.now().isBefore(this.expiresAt);
  }

  public boolean isExpired() {
    return !LocalDateTime.now().isBefore(this.expiresAt);
  }

  /**
   * Marks token as consumed. Called inside the transactional reset operation. After this: any
   * further use of this token triggers reuse detection.
   */
  public void markUsed() {
    this.used = true;
    this.usedAt = LocalDateTime.now();
  }
}
