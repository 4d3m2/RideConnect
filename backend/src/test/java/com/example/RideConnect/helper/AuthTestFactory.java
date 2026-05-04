package com.example.RideConnect.helper;

import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.AuthTokensResponseDto;
import com.example.RideConnect.domain.entity.PasswordResetToken;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * AuthTestFactory — test data for auth-specific scenarios.
 *
 * <p>Extends the philosophy of UserTestFactory: - Fixed UUIDs — reproducible failures - Valid
 * objects by default — tests mutate only what they need - Named by scenario — reads like a sentence
 * in test assertions
 */
public final class AuthTestFactory {

  private AuthTestFactory() {}

  // ── Fixed identifiers ──────────────────────────────────────────
  public static final UUID LOCAL_USER_ID = UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
  public static final UUID OAUTH2_USER_ID = UUID.fromString("aaaa0000-0000-0000-0000-000000000002");
  public static final UUID PENDING_USER_ID =
      UUID.fromString("aaaa0000-0000-0000-0000-000000000003");
  public static final String TOKEN_ID = "bbbb0000-0000-0000-0000-000000000001";
  public static final String RAW_ACCESS_TOKEN = "raw.access.token";
  public static final String RAW_REFRESH_TOKEN = "raw.refresh.token";
  public static final String TOKEN_HASH = "a".repeat(64); // 64-char hex placeholder
  public static final String RESET_TOKEN_HASH = "b".repeat(64);

  // ═══════════════════════════════════════════════════════════════
  // USER ENTITIES
  // ═══════════════════════════════════════════════════════════════

  /** A fully active LOCAL user — the happy path subject. */
  public static User aLocalUser() {
    return User.builder()
        .id(LOCAL_USER_ID)
        .name("John")
        .lastname("Doe")
        .birthDate(LocalDate.of(1990, 5, 15))
        .sex(Sex.MALE)
        .cin("12345678")
        .email("john@example.com")
        .phone("+21612345678")
        .password("$2a$10$hashedpassword")
        .roles(Set.of(Role.ROLE_PASSENGER))
        .authProvider(AuthProvider.LOCAL)
        .status(UserStatus.ACTIVE)
        .verified(true)
        .profileComplete(true)
        .build();
  }

  /** A PENDING LOCAL user — registered, not yet email-verified. */
  public static User aPendingUser() {
    User user = aLocalUser();
    user.setId(PENDING_USER_ID);
    user.setStatus(UserStatus.PENDING);
    user.setVerified(false);
    return user;
  }

  /** A PENDING user WITH a valid verification token applied. */
  public static User aPendingUserWithVerificationToken() {
    User user = aPendingUser();
    user.applyVerificationToken(TOKEN_HASH, LocalDateTime.now().plusHours(24));
    return user;
  }

  /** A PENDING user with an EXPIRED verification token. */
  public static User aPendingUserWithExpiredToken() {
    User user = aPendingUser();
    user.applyVerificationToken(
        TOKEN_HASH, LocalDateTime.now().minusHours(1) // already expired
        );
    return user;
  }

  /** A Google OAuth2 user — no password, providerId set, ACTIVE. */
  public static User anOAuth2User() {
    return User.builder()
        .id(OAUTH2_USER_ID)
        .name("Jane")
        .lastname("OAuth")
        .email("jane@gmail.com")
        .phone("")
        .cin("OAUTH2-10928...")
        .sex(Sex.NOT_SPECIFIED)
        .password(null) // ← OAuth2 users have no password
        .roles(Set.of(Role.ROLE_PASSENGER))
        .authProvider(AuthProvider.GOOGLE)
        .providerId("10928475683920384756")
        .status(UserStatus.ACTIVE)
        .verified(true)
        .profileComplete(false) // first OAuth2 login
        .build();
  }

  /** A suspended user — should not be able to login. */
  public static User aSuspendedUser() {
    User user = aLocalUser();
    user.setStatus(UserStatus.SUSPENDED);
    return user;
  }

  // ═══════════════════════════════════════════════════════════════
  // REQUEST DTOs
  // ═══════════════════════════════════════════════════════════════

  public static RegisterRequestDto aRegisterRequest() {
    return RegisterRequestDto.builder()
        .name("John")
        .lastname("Doe")
        .birthDate(LocalDate.of(1990, 5, 15))
        .sex(Sex.MALE)
        .cin("12345678")
        .address("123 Main St")
        .email("john@example.com")
        .phone("+21612345678")
        .password("SecureP@ss1")
        .roles(Set.of(Role.ROLE_PASSENGER))
        .build();
  }

  public static LoginRequestDto aLoginRequest() {
    return new LoginRequestDto("john@example.com", "SecureP@ss1");
  }

  public static LoginRequestDto aLoginRequestWith(String email, String password) {
    return new LoginRequestDto(email, password);
  }

  public static RefreshRequestDto aRefreshRequest() {
    return new RefreshRequestDto(RAW_REFRESH_TOKEN);
  }

  public static ChangePasswordRequestDto aChangePasswordRequest() {
    return new ChangePasswordRequestDto(
        "SecureP@ss1", // current
        "NewSecure@123" // new
        );
  }

  public static ResetPasswordRequestDto aResetPasswordRequest(String token) {
    return new ResetPasswordRequestDto(token, "NewSecure@123");
  }

  // ═══════════════════════════════════════════════════════════════
  // TOKEN ENTITIES
  // ═══════════════════════════════════════════════════════════════

  /** An active, non-revoked, non-expired refresh token. */
  public static RefreshToken anActiveRefreshToken(User user) {
    return RefreshToken.builder()
        .id(UUID.randomUUID())
        .user(user)
        .tokenHash(TOKEN_HASH)
        .tokenId(TOKEN_ID)
        .revoked(false)
        .expiresAt(LocalDateTime.now().plusDays(7))
        .createdAt(LocalDateTime.now())
        .build();
  }

  /** A REVOKED refresh token — triggers reuse detection. */
  public static RefreshToken aRevokedRefreshToken(User user) {
    RefreshToken token = anActiveRefreshToken(user);
    token.revoke();
    return token;
  }

  /** An EXPIRED refresh token — server-side expiry. */
  public static RefreshToken anExpiredRefreshToken(User user) {
    return RefreshToken.builder()
        .id(UUID.randomUUID())
        .user(user)
        .tokenHash(TOKEN_HASH)
        .tokenId(TOKEN_ID)
        .revoked(false)
        .expiresAt(LocalDateTime.now().minusHours(1)) // already expired
        .createdAt(LocalDateTime.now().minusDays(8))
        .build();
  }

  /** A valid password reset token. */
  public static PasswordResetToken aValidResetToken(User user) {
    return PasswordResetToken.builder()
        .id(UUID.randomUUID())
        .user(user)
        .tokenHash(RESET_TOKEN_HASH)
        .used(false)
        .expiresAt(LocalDateTime.now().plusHours(1))
        .createdAt(LocalDateTime.now())
        .build();
  }

  /** A USED reset token — triggers reuse detection. */
  public static PasswordResetToken aUsedResetToken(User user) {
    PasswordResetToken token = aValidResetToken(user);
    token.markUsed();
    return token;
  }

  /** An EXPIRED reset token. */
  public static PasswordResetToken anExpiredResetToken(User user) {
    return PasswordResetToken.builder()
        .id(UUID.randomUUID())
        .user(user)
        .tokenHash(RESET_TOKEN_HASH)
        .used(false)
        .expiresAt(LocalDateTime.now().minusMinutes(5))
        .createdAt(LocalDateTime.now().minusHours(2))
        .build();
  }

  // ═══════════════════════════════════════════════════════════════
  // RESPONSE DTOs
  // ═══════════════════════════════════════════════════════════════

  public static AuthTokensResponseDto aTokenResponse() {
    return AuthTokensResponseDto.of(RAW_ACCESS_TOKEN, RAW_REFRESH_TOKEN, 900_000L);
  }
}
