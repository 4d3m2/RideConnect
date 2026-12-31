package com.example.RideConnect.application.service;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.PasswordResetToken;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.UserStatus;
import com.example.RideConnect.infrastructure.email.EmailJobType;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import com.example.RideConnect.infrastructure.security.jwt.TokenClaims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

/**
 * AuthService — orchestrates all authentication use cases.
 *
 * <p>Coordinate: register() → create PENDING user, send verification email verifyEmail() → activate
 * account login() → validate credentials, issue token pair refresh() → rotate tokens with reuse
 * detection logout() → revoke single session
 *
 * <p>Security principles enforced here: - No email enumeration (same error for wrong email OR wrong
 * password) - Token reuse = nuclear option (all sessions revoked) - Hash mismatch = nuclear option
 * (tampered token) - PENDING users cannot login (isEnabled() guard at Spring Security level) -
 * OAuth2 users cannot use credential login - All token operations are atomic (@Transactional)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  private final TransactionOperations transactions;
  private final UserRepository userRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtService jwtService;
  private final PasswordEncoder passwordEncoder;
  private final EmailQueuePort emailQueuePort;
  private final PasswordResetTokenRepository passwordResetTokenRepository;

  /*
   * Notice: no UserService injection.
   * AuthService and UserService are peers in the application layer.
   * AuthService uses UserRepository directly to avoid:
   *   - Circular dependency risk
   *   - Double transaction management
   *   - Confusion about which service "owns" the User entity
   */

  // ═══════════════════════════════════════════════════════════════
  // REGISTER
  // ═══════════════════════════════════════════════════════════════

  public MessageResponseDto register(RegisterRequestDto dto) {
    // A concurrent insert can win after the prechecks, even at commit-time flush.
    UUID created;
    try {
      created = transactions.execute(status -> registerInTransaction(dto));
    } catch (RuntimeException failure) {
      if (!userRepository.isRegistrationConflict(failure)) throw failure;
      created = null;
    }
    if (created != null) log.info(LogMessages.AUTH.REGISTER_SUCCESS(created));
    return MessageResponseDto.of(ErrorMessages.AUTH.REGISTRATION_SUCCESS());
  }

  private UUID registerInTransaction(RegisterRequestDto dto) {
    // Apply the same password cost and public response to duplicate identifiers.
    User user = buildUserFromRegistration(dto);
    if (userRepository.existsByEmail(dto.email()) || userRepository.existsByCin(dto.cin())) {
      return null;
    }

    // ── Domain validation ──────────────────────────────────────
    try {
      user.validate();
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.USER.VALIDATION_FAILED("register", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    // ── Persist ────────────────────────────────────────────────
    User savedUser = userRepository.save(user);

    // ── Verification token ─────────────────────────────────────
    String proof = emailQueuePort.enqueue(savedUser.getId(), EmailJobType.VERIFICATION);
    savedUser.applyVerificationToken(
        jwtService.hashToken(proof), LocalDateTime.now().plusHours(24));
    userRepository.save(savedUser);
    return savedUser.getId();
  }

  // ═══════════════════════════════════════════════════════════════
  // VERIFY EMAIL
  // ═══════════════════════════════════════════════════════════════

  /**
   * Activates a user account by validating their email verification token.
   *
   * <p>Flow: 1. Hash the incoming raw token 2. Find user by token hash (not by email — we don't
   * have it) 3. Domain check: is the token valid + not expired? 4. Activate the account (sets
   * ACTIVE + verified, clears token) 5. Save
   *
   * @param rawToken the token from the verification link query param
   */
  @Transactional
  public MessageResponseDto verifyEmail(String rawToken) {

    String tokenHash = jwtService.hashToken(rawToken);

    User user =
        userRepository
            .findByVerificationTokenHash(tokenHash)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.AUTH.VERIFICATION_TOKEN_INVALID());
                  /*
                   * WHY generic message?
                   * "Token not found" vs "Token expired" leaks information.
                   * Both return the same message — user just knows it didn't work.
                   */
                  return new BadRequestException(ErrorMessages.AUTH.VERIFICATION_LINK_INVALID());
                });

    // Domain validates: correct hash AND not expired
    if (user.getStatus() != UserStatus.PENDING || !user.isVerificationTokenValid(tokenHash)) {
      log.warn(LogMessages.AUTH.VERIFICATION_TOKEN_INVALID());
      throw new BadRequestException(ErrorMessages.AUTH.VERIFICATION_LINK_INVALID());
    }

    // Domain method handles: verified=true, status=ACTIVE, clear token
    user.activate();
    userRepository.save(user);

    log.info(LogMessages.AUTH.VERIFICATION_SUCCESS(user.getId()));

    return MessageResponseDto.of(ErrorMessages.AUTH.EMAIL_VERIFIED_SUCCESS());
  }

  // ═══════════════════════════════════════════════════════════════
  // LOGIN
  // ═══════════════════════════════════════════════════════════════

  @Transactional
  public AuthResult login(LoginRequestDto dto) {
    User user =
        userRepository
            .findByEmailForAuth(dto.email())
            .filter(account -> account.getAuthProvider().isLocal())
            .orElseThrow(
                () -> {
                  performDummyPasswordCheck();
                  return new UnauthorizedException(ErrorMessages.AUTH.INVALID_CREDENTIALS());
                });

    // ── Password verification ──────────────────────────────────
    if (!passwordEncoder.matches(dto.password(), user.getPassword())) {
      throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_CREDENTIALS());
    }
    /*
     * Same error message as "user not found" — intentional.
     * Attacker cannot distinguish "no such user" from "wrong password".
     */

    // ── Account state check ────────────────────────────────────
    if (user.getStatus() == UserStatus.PENDING) {
      /*
       * User registered but hasn't verified their email.
       * Spring Security would throw DisabledException here,
       * but that gives a generic message. We throw BadRequestException
       * with a specific actionable message BEFORE Spring Security
       * gets involved, because we're in AuthService (not the filter chain).
       *
       * This replaces the DisabledException handler in GlobalExceptionHandler
       * for the /auth/login endpoint specifically.
       */
      log.warn(LogMessages.AUTH.LOGIN_ACCOUNT_NOT_ACTIVE(user.getId()));
      throw new BadRequestException(ErrorMessages.AUTH.ACCOUNT_PENDING_VERIFICATION());
    }

    if (user.getStatus() != UserStatus.ACTIVE || !user.isVerified()) {
      log.warn(LogMessages.AUTH.LOGIN_ACCOUNT_NOT_ACTIVE(user.getId()));
      throw new UnauthorizedException(ErrorMessages.AUTH.ACCOUNT_NOT_ACTIVE());
    }

    // ── Issue token pair ───────────────────────────────────────
    AuthResult result =
        issueTokenPair(user, UUID.randomUUID(), jwtService.calculateRefreshTokenExpiry());

    log.info(LogMessages.AUTH.LOGIN_SUCCESS(user.getId()));
    return result;
  }

  // ═══════════════════════════════════════════════════════════════
  // REFRESH
  // ═══════════════════════════════════════════════════════════════

  @Transactional
  public AuthResult loginWithProvider(UUID id, AuthProvider provider, String subject) {
    User user = locked(id);
    if (!user.isActive()
        || !provider.isOAuth2()
        || user.getAuthProvider() != provider
        || subject == null
        || !subject.equals(user.getProviderId())) {
      throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_CREDENTIALS());
    }
    return issueTokenPair(user, UUID.randomUUID(), jwtService.calculateRefreshTokenExpiry());
  }

  private User locked(UUID userId) {
    return userRepository
        .lockAccount(userId)
        .orElseThrow(() -> new UnauthorizedException(ErrorMessages.AUTH.INVALID_REFRESH_TOKEN()));
  }

  // Only expected denials commit security writes. Persistence and signing errors roll back.
  @Transactional(noRollbackFor = UnauthorizedException.class)
  public AuthResult refresh(String rawRefreshToken) {
    TokenClaims claims;
    try {
      claims = jwtService.verifyRefreshToken(rawRefreshToken);
    } catch (ExpiredJwtException ex) {
      throw new UnauthorizedException(ErrorMessages.AUTH.REFRESH_TOKEN_EXPIRED());
    } catch (JwtException | IllegalArgumentException ex) {
      throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_REFRESH_TOKEN());
    }
    // Always lock the account first, just like the operator script. Read the token
    // in a separate statement so READ COMMITTED sees the previous rotation.
    User user = locked(claims.userId());
    RefreshToken stored =
        refreshTokenRepository
            .findByTokenIdIncludingRevoked(claims.tokenId())
            .filter(t -> claims.userId().equals(t.getUser().getId()))
            .orElseThrow(
                () -> new UnauthorizedException(ErrorMessages.AUTH.INVALID_REFRESH_TOKEN()));
    if (stored.isRevoked()
        || !stored.getTokenHash().equals(jwtService.hashToken(rawRefreshToken))) {
      refreshTokenRepository.revokeAllForUser(user.getId());
      log.warn("Session replay or token mismatch. Revoked account sessions");
      throw new UnauthorizedException(ErrorMessages.AUTH.SECURITY_EVENT_DETECTED());
    }
    stored.revoke();
    refreshTokenRepository.save(stored);
    if (stored.isExpired())
      throw new UnauthorizedException(ErrorMessages.AUTH.REFRESH_TOKEN_EXPIRED());
    if (!user.isActive()) throw new UnauthorizedException(ErrorMessages.AUTH.ACCOUNT_NOT_ACTIVE());
    // Rotation cannot extend the original server-side deadline.
    return issueTokenPair(user, stored.getFamilyId(), stored.getExpiresAt());
  }

  @Transactional
  public MessageResponseDto logout(UUID userId, String tokenId) {
    locked(userId);
    refreshTokenRepository.revokeFamily(userId, tokenId);
    return MessageResponseDto.of(ErrorMessages.AUTH.LOGOUT_SUCCESS());
  }

  @Transactional
  public MessageResponseDto changePassword(
      UUID userId, String tokenId, ChangePasswordRequestDto dto) {

    log.info(LogMessages.AUTH.CHANGE_PASSWORD_START(userId));

    // ── Load user ──────────────────────────────────────────────
    User user = locked(userId);
    if (!user.isActive() || userRepository.findSessionUser(userId, tokenId).isEmpty()) {
      throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_ACCESS_TOKEN());
    }
    try {
      user.guardIsLocalAccount();
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.AUTH.CHANGE_PASSWORD_REJECTED_NOT_LOCAL(userId));
      throw new BadRequestException(
          ErrorMessages.AUTH.NON_LOCAL_ACCOUNT_OPERATION(
              user.getAuthProvider().name(), user.getId()));
    }

    // ── Verify current password ────────────────────────────────
    if (!passwordEncoder.matches(dto.currentPassword(), user.getPassword())) {
      log.warn(LogMessages.AUTH.CHANGE_PASSWORD_WRONG_CURRENT(userId));
      throw new BadRequestException(ErrorMessages.AUTH.PASSWORD_CHANGE_INCORRECT_CURRENT());
      /*
       * WHY BadRequestException and not UnauthorizedException here?
       *
       * The user IS authenticated — their session is valid.
       * The wrong current password is a bad REQUEST, not an auth failure.
       * 400 is semantically correct: "your input was wrong."
       * 401 would imply their session is invalid, which it isn't.
       */
    }

    // ── Update password ────────────────────────────────────────
    user.setPassword(passwordEncoder.encode(dto.newPassword()));
    userRepository.save(user);

    // ── Revoke all sessions ────────────────────────────────────
    int revokedCount = refreshTokenRepository.revokeAllForUser(userId);
    log.info(LogMessages.AUTH.CHANGE_PASSWORD_SUCCESS(userId));
    log.info(
        LogMessages.AUTH.REFRESH_ALL_REVOKED(userId, "PASSWORD_CHANGED count=" + revokedCount));

    return MessageResponseDto.of(ErrorMessages.AUTH.PASSWORD_CHANGE_SUCCESS());
  }

  // REQUEST PASSWORD RESET
  @Transactional
  public MessageResponseDto requestPasswordReset(String email) {
    userRepository
        .findByEmailForAuth(email)
        .ifPresent(
            user -> {
              if (!user.isActive()
                  || !user.getAuthProvider().isLocal()
                  || userRepository.hasAdminGrant(user.getId())) return;

              // ── Rate limiting ──────────────────────────────────────
              long pendingTokens =
                  passwordResetTokenRepository.countActiveTokensByUser(user.getId());

              if (pendingTokens >= 3) {
                /*
                 * User already has 3 active (unsed, unexpired) reset tokens.
                 * Silently skip — don't send another email.
                 *
                 * WHY silent? Same enumeration argument:
                 * "Too many reset requests" reveals the email exists.
                 * We silently drop it — the user will eventually use
                 * one of the existing tokens or they expire in 1 hour.
                 *
                 * later we'll add IP-based rate limiting at the
                 * API gateway level for stronger protection.
                 */
                log.warn(LogMessages.AUTH.RESET_RATE_LIMITED(user.getId(), pendingTokens));
                return;
              }

              // ── Generate token ─────────────────────────────────────
              String rawToken = emailQueuePort.enqueue(user.getId(), EmailJobType.PASSWORD_RESET);
              String tokenHash = jwtService.hashToken(rawToken);

              PasswordResetToken resetToken =
                  PasswordResetToken.builder()
                      .user(user)
                      .tokenHash(tokenHash)
                      .expiresAt(LocalDateTime.now().plusHours(1))
                      /*
                       * 1 hour TTL for password reset.
                       * Short enough to limit exposure window.
                       * Long enough that users on mobile email clients
                       * can open the link without it expiring mid-session.
                       */
                      .used(false)
                      .build();

              passwordResetTokenRepository.save(resetToken);
            });
    return MessageResponseDto.of(ErrorMessages.AUTH.PASSWORD_RESET_REQUESTED());
    /*
     * This exact wording is the industry standard for
     * enumeration-safe reset responses.
     * "If an account...exists" — never confirms or denies.
     */
  }

  // RESET PASSWORD
  /**
   * Resets a user's password using a token from the reset email.
   *
   * <p>This is the most transactionally sensitive auth operation. Three things must happen
   * atomically: 1. Update the user's password 2. Mark the reset token as used 3. Revoke all active
   * sessions
   *
   * <p>If any one fails, ALL three roll back.
   *
   * <p>Why atomic? Password updated but token not marked used → attacker can reset again with same
   * link
   *
   * <p>Password updated but sessions not revoked → attacker who had the old sessions keeps access
   *
   * <p>Token marked used but password not updated → legitimate user locked out, reset link consumed
   *
   * <p>All three or none. @Transactional enforces this.
   *
   * <p>Reuse detection: if a USED token is presented: → Someone is replaying a consumed reset link
   * → Could mean the reset email was intercepted → Nuclear option: revoke all sessions → User must
   * log in again (or request a new reset)
   */
  @Transactional(noRollbackFor = BadRequestException.class)
  public MessageResponseDto resetPassword(ResetPasswordRequestDto dto) {
    String tokenHash = jwtService.hashToken(dto.token());
    User user =
        userRepository
            .lockResetOwner(tokenHash)
            .filter(
                u ->
                    u.isActive()
                        && u.getAuthProvider().isLocal()
                        && !userRepository.hasAdminGrant(u.getId()))
            .orElseThrow(
                () -> new BadRequestException(ErrorMessages.AUTH.PASSWORD_RESET_LINK_INVALID()));
    PasswordResetToken resetToken =
        passwordResetTokenRepository
            .findByHashIncludingUsed(tokenHash)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.AUTH.RESET_TOKEN_INVALID());
                  return new BadRequestException(ErrorMessages.AUTH.PASSWORD_RESET_LINK_INVALID());
                });

    // ── Step 2: Reuse detection ────────────────────────────────
    if (resetToken.isUsed()) {
      int revokedCount = refreshTokenRepository.revokeAllForUser(resetToken.getUser().getId());
      /*
       * resetToken.getUser().getId() is safe here — Hibernate
       * can resolve the ID from a proxy without initializing it.
       * getId() on a proxy = no DB call. setPassword() = DB call needed.
       * The distinction matters.
       */
      log.warn(
          LogMessages.AUTH.RESET_TOKEN_REUSE(resetToken.getUser().getId(), resetToken.getId()));
      log.warn(
          LogMessages.AUTH.REFRESH_ALL_REVOKED(
              resetToken.getUser().getId(), "RESET_TOKEN_REUSE count=" + revokedCount));
      throw new BadRequestException(ErrorMessages.AUTH.PASSWORD_RESET_LINK_INVALID());
    }

    // ── Step 3: Expiry check ───────────────────────────────────
    if (resetToken.isExpired()) {
      log.warn(LogMessages.AUTH.RESET_TOKEN_INVALID());
      throw new BadRequestException(ErrorMessages.AUTH.PASSWORD_RESET_LINK_INVALID());
    }

    // ── Step 4: Load the REAL managed user entity ─────────────
    user.setPassword(passwordEncoder.encode(dto.newPassword()));
    userRepository.save(user);

    // 5b: Mark token as used
    resetToken.markUsed();
    passwordResetTokenRepository.save(resetToken);

    // 5c: Revoke all sessions
    // flushAutomatically on the query ensures 5a+5b are flushed first
    int revokedCount = refreshTokenRepository.revokeAllForUser(user.getId());

    log.info(LogMessages.AUTH.RESET_SUCCESS(user.getId()));
    log.info(
        LogMessages.AUTH.REFRESH_ALL_REVOKED(user.getId(), "PASSWORD_RESET count=" + revokedCount));

    return MessageResponseDto.of(ErrorMessages.AUTH.PASSWORD_RESET_SUCCESS());
  }

  // ═══════════════════════════════════════════════════════════════
  // PRIVATE HELPERS
  // ═══════════════════════════════════════════════════════════════

  /**
   * Issues a new access + refresh token pair for a user.
   *
   * <p>This is the ONLY place in AuthService where token pair generation and DB persistence happen
   * together. Called by: login() and refresh().
   *
   * <p>Steps: 1. Generate a new tokenId (links the two tokens as a family) 2. Generate JWT access
   * token (short-lived, carries identity) 3. Generate JWT refresh token (long-lived, minimal
   * claims) 4. Hash the refresh token for DB storage 5. Persist RefreshToken entity 6. Return the
   * raw tokens to the caller
   *
   * <p>The raw refresh token is returned to the client exactly once. After this method returns, we
   * only have the hash. If the raw token is lost (e.g., response dropped), the user must re-login.
   */
  private AuthResult issueTokenPair(User user, UUID familyId, LocalDateTime expiresAt) {
    // ── Generate the tokenId that links both tokens ────────────
    String tokenId = UUID.randomUUID().toString();

    // ── Generate both JWTs ─────────────────────────────────────
    String accessToken = jwtService.generateAccessToken(user, tokenId);
    String refreshToken = jwtService.generateRefreshToken(user.getId(), tokenId);

    // ── Hash the refresh token for safe DB storage ─────────────
    String tokenHash = jwtService.hashToken(refreshToken);

    // ── Persist the refresh token record ───────────────────────
    RefreshToken refreshTokenEntity =
        RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .tokenId(tokenId)
            .familyId(familyId)
            .expiresAt(expiresAt)
            .revoked(false)
            .build();

    refreshTokenRepository.save(refreshTokenEntity);

    return new AuthResult(user, accessToken, refreshToken);
  }

  /**
   * Builds a User domain entity from a RegisterRequestDto.
   *
   * <p>Handles registration-specific defaults explicitly: - authProvider = LOCAL - status = PENDING
   * - verified = false - password = encoded
   */
  private User buildUserFromRegistration(RegisterRequestDto dto) {
    return User.builder()
        .name(dto.name())
        .lastname(dto.lastname())
        .birthDate(dto.birthDate())
        .sex(dto.sex())
        .cin(dto.cin())
        .address(dto.address())
        .email(dto.email())
        .phone(dto.phone())
        .password(passwordEncoder.encode(dto.password()))
        .roles(Set.of(Role.ROLE_PASSENGER))
        .photo(dto.photo())
        // ── Security-enforced defaults ────────────────────────
        .authProvider(AuthProvider.LOCAL)
        .status(UserStatus.PENDING)
        .verified(false)
        .profileComplete(true)
        .rating(null)
        .build();
  }

  private void performDummyPasswordCheck() {
    // Use the current encoder and discard the result. No stored credential is required.
    passwordEncoder.encode("unused");
  }
}
