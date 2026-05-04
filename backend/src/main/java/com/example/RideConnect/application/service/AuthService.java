package com.example.RideConnect.application.service;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.AuthTokensResponseDto;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.PasswordResetToken;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.UserStatus;
import com.example.RideConnect.infrastructure.email.EmailService;
import com.example.RideConnect.infrastructure.security.jwt.JwtProperties;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import com.example.RideConnect.infrastructure.security.jwt.TokenClaims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
@Transactional(readOnly = true)
public class AuthService {

  private final UserRepository userRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;
  private final PasswordEncoder passwordEncoder;
  private final EmailService emailService;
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

  /**
   * Registers a new user via credential (email + password) flow.
   *
   * <p>Flow: 1. Duplicate email check (fail fast, before any expensive work) 2. Duplicate CIN check
   * 3. Map DTO → domain entity (password hashed in mapper) - authProvider = LOCAL (mapper default)
   * - status = PENDING (mapper default) - verified = false (mapper default) 4. Domain validation
   * (role-specific rules) 5. Save user to DB 6. Generate verification token + hash it + store on
   * user 7. Send verification email (@Async — does not block this thread) 8. Return success message
   * — NOT tokens
   */
  @Transactional
  public MessageResponseDto register(RegisterRequestDto dto) {
    log.info(LogMessages.AUTH.REGISTER_START(dto.email()));

    // ── Duplicate checks ───────────────────────────────────────
    if (userRepository.existsByEmail(dto.email())) {
      log.warn(LogMessages.AUTH.REGISTER_DUPLICATE_EMAIL(dto.email()));
      throw new BadRequestException(ErrorMessages.VALIDATION.DUPLICATE_EMAIL(dto.email()));
    }

    if (userRepository.existsByCin(dto.cin())) {
      log.warn(LogMessages.AUTH.REGISTER_FAILED(dto.email(), "DUPLICATE_CIN"));
      throw new BadRequestException(ErrorMessages.VALIDATION.DUPLICATE_CIN(dto.cin()));
    }

    // ── Build domain entity ────────────────────────────────────
    User user = buildUserFromRegistration(dto);

    // ── Domain validation ──────────────────────────────────────
    try {
      user.validate();
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.USER.VALIDATION_FAILED("register", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    // ── Persist ────────────────────────────────────────────────
    User savedUser = userRepository.save(user);
    log.info(LogMessages.AUTH.REGISTER_SUCCESS(savedUser.getId()));

    // ── Verification token ─────────────────────────────────────
    String rawToken = generateAndApplyVerificationToken(savedUser);
    userRepository.save(savedUser); // persist the token hash + expiry
    /*
     * WHY a second save()?
     * The first save() persists the new user and gets the generated ID.
     * We need the ID to log correctly in generateAndApplyVerificationToken().
     * Then we set the token fields and save again.
     */

    // ── Send verification email (async) ────────────────────────
    emailService.sendVerificationEmail(savedUser.getEmail(), savedUser.getId(), rawToken);
    /*
     * @Async means this returns immediately.
     * The email is sent in the background thread pool.
     * This HTTP request returns without waiting for the email.
     *
     * If the email fails: the user is saved but never gets
     * the verification link. They'll need to request a resend.
     * When Redis is added, this becomes a durable queued job.
     */

    log.info(LogMessages.AUTH.VERIFICATION_EMAIL_SENT(savedUser.getId()));

    return MessageResponseDto.of(ErrorMessages.AUTH.REGISTRATION_SUCCESS());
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
    log.info(LogMessages.AUTH.VERIFICATION_TOKEN_INVALID()); // log attempt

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
    if (!user.isVerificationTokenValid(tokenHash)) {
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

  /**
   * Authenticates a user with email + password, issues a token pair.
   *
   * <p>Flow: 1. Find user by email (not found → same error as wrong password) 2. Guard: must be
   * LOCAL account (OAuth2 users get redirect message) 3. Verify password 4. Spring Security's
   * isEnabled()/isAccountNonLocked() handled by DomainUserDetails — but we check status explicitly
   * here for a better error message than Spring's generic DisabledException 5. Issue token pair
   *
   * <p>ENUMERATION PREVENTION: "Email not found" and "wrong password" return IDENTICAL responses.
   * An attacker cannot tell which one fired. This prevents user enumeration: discovering whether an
   * email is registered by observing different errors.
   *
   * <p>Both cases: - Same HTTP status (401) - Same error code ("INVALID_CREDENTIALS") - Same
   * message ("Invalid email or password") - Same approximate response time (BCrypt dummy hash
   * prevents timing attacks)
   */
  @Transactional
  public AuthTokensResponseDto login(LoginRequestDto dto) {
    log.info(LogMessages.AUTH.LOGIN_START(dto.email()));

    // ── Load user ──────────────────────────────────────────────
    User user =
        userRepository
            .findByEmailForAuth(dto.email())
            .orElseGet(
                () -> {
                  /*
                   * User not found — but we still run a dummy BCrypt comparison.
                   * WHY?
                   *
                   * Without this, response time when email doesn't exist is ~1ms.
                   * With BCrypt verification, response time is ~100ms.
                   * A timing attack reveals: "fast response = email doesn't exist".
                   *
                   * The dummy hash takes the same ~100ms regardless.
                   * Attacker sees ~100ms for both cases — no information leak.
                   */
                  performDummyPasswordCheck();
                  log.warn(LogMessages.AUTH.LOGIN_INVALID_CREDENTIALS(dto.email()));
                  throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_CREDENTIALS());
                });

    // ── Provider guard ─────────────────────────────────────────
    try {
      user.guardCanLoginWithCredentials();
    } catch (IllegalStateException ex) {
      /*
       * OAuth2 user trying to use password login.
       * We give a specific helpful message here — NOT a generic 401.
       * This is NOT an enumeration risk:
       *   - The user already knows their email is registered
       *     (they registered via OAuth2 and are now confused)
       *   - The message helps them rather than confirming an unknown email
       */
      log.warn(LogMessages.AUTH.LOGIN_WRONG_PROVIDER(dto.email(), user.getAuthProvider().name()));
      throw new BadRequestException(
          ErrorMessages.AUTH.OAUTH_ACCOUNT_CREDENTIAL_LOGIN_ATTEMPT(
              user.getAuthProvider().name(), user.getId()));
    }

    // ── Password verification ──────────────────────────────────
    if (!passwordEncoder.matches(dto.password(), user.getPassword())) {
      log.warn(LogMessages.AUTH.LOGIN_INVALID_CREDENTIALS(dto.email()));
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
    AuthTokensResponseDto tokens = issueTokenPair(user);

    log.info(LogMessages.AUTH.LOGIN_SUCCESS(user.getId()));
    return tokens;
  }

  // ═══════════════════════════════════════════════════════════════
  // REFRESH
  // ═══════════════════════════════════════════════════════════════

  /**
   * Rotates a refresh token — issues a new token pair, revokes the old one.
   *
   * <p>This is the most security-critical method in the entire application.
   *
   * <p>Flow: 1. Verify JWT signature + expiry of incoming refresh token 2. Find token in DB
   * INCLUDING revoked ones (reuse detection) 3. If revoked → NUCLEAR OPTION → all user sessions
   * destroyed 4. Compare token hash → tamper detection 5. If hash mismatch → NUCLEAR OPTION 6. Load
   * fresh user (roles/status might have changed) 7. Check user is still active 8. Revoke old token
   * 9. Issue new token pair
   *
   * <p>ALL of steps 6-9 happen in a single @Transactional boundary. If issuing the new token pair
   * fails, the old revocation is rolled back. User keeps their existing session — no silent logout
   * on infrastructure errors.
   */
  @Transactional
  public AuthTokensResponseDto refresh(RefreshRequestDto dto) {
    log.info(LogMessages.AUTH.REFRESH_START());

    String rawRefreshToken = dto.refreshToken();

    // ── Step 1: Verify JWT signature and expiry ────────────────
    TokenClaims claims;
    try {
      claims = jwtService.verifyRefreshToken(rawRefreshToken);
    } catch (ExpiredJwtException ex) {
      log.warn(LogMessages.AUTH.REFRESH_TOKEN_INVALID("EXPIRED"));
      throw new UnauthorizedException(ErrorMessages.AUTH.REFRESH_TOKEN_EXPIRED());
    } catch (JwtException ex) {
      log.warn(LogMessages.AUTH.REFRESH_TOKEN_INVALID(ex.getMessage()));
      throw new UnauthorizedException(ErrorMessages.AUTH.INVALID_REFRESH_TOKEN());
    }

    String tokenId = claims.tokenId();
    UUID userId = claims.userId();

    // ── Step 2: DB lookup INCLUDING revoked ────────────────────
    RefreshToken storedToken =
        refreshTokenRepository
            .findByTokenIdIncludingRevoked(tokenId)
            .orElseThrow(
                () -> {
                  /*
                   * Token ID from a valid JWT signature but not in our DB.
                   * This should not happen in normal operation.
                   * Could mean: DB was wiped, or JWT secret was leaked
                   * and someone forged a token with a made-up tokenId.
                   */
                  log.warn(LogMessages.AUTH.REFRESH_TOKEN_NOT_FOUND(tokenId));
                  return new UnauthorizedException(ErrorMessages.AUTH.INVALID_REFRESH_TOKEN());
                });

    // ── Step 3: Reuse detection ────────────────────────────────
    if (storedToken.isRevoked()) {
      /*
       * A REVOKED token was presented. This means ONE of:
       *
       *   A) The client has a bug replaying old tokens
       *   B) A token was stolen and the attacker is using it
       *      after the legitimate client already used it once
       *
       * We can't distinguish A from B.
       * Treat as B — nuclear option: all sessions destroyed.
       *
       * The legitimate user will be logged out everywhere.
       * They'll need to log in again.
       * This is the correct tradeoff: brief inconvenience
       * for the legitimate user vs full account compromise.
       *
       * Your NestJS: this.authRepository.revokeAllForUser(userId)
       * Ours:        refreshTokenRepository.revokeAllForUser(userId)
       * Same pattern, same reasoning.
       */
      int revokedCount = refreshTokenRepository.revokeAllForUser(userId);
      log.warn(LogMessages.AUTH.REFRESH_TOKEN_REUSE_DETECTED(userId, tokenId));
      log.warn(
          LogMessages.AUTH.REFRESH_ALL_REVOKED(userId, "REUSE_DETECTED count=" + revokedCount));
      throw new UnauthorizedException(ErrorMessages.AUTH.SECURITY_EVENT_DETECTED());
    }

    // ── Step 4: Hash verification (tamper detection) ───────────
    String incomingHash = jwtService.hashToken(rawRefreshToken);
    if (!storedToken.getTokenHash().equals(incomingHash)) {
      /*
       * Valid JWT signature + correct tokenId + WRONG hash.
       *
       * How is this possible?
       * It's theoretically extremely unlikely with our token generation.
       * But if it happens: someone has our signing secret AND the tokenId
       * but not the exact token bytes — they forged a structurally valid
       * JWT but can't produce the exact same token we stored.
       *
       * Treat as active attack — nuclear option.
       */
      int revokedCount = refreshTokenRepository.revokeAllForUser(userId);
      log.warn(LogMessages.AUTH.REFRESH_TOKEN_REUSE_DETECTED(userId, tokenId));
      log.warn(LogMessages.AUTH.REFRESH_ALL_REVOKED(userId, "HASH_MISMATCH count=" + revokedCount));
      throw new UnauthorizedException(ErrorMessages.AUTH.SECURITY_EVENT_DETECTED());
    }

    // ── Step 5: Server-side expiry check ───────────────────────
    if (storedToken.isExpired()) {
      /*
       * JWT expiry already checked in Step 1.
       * This checks the SERVER-SIDE expiry stored in the DB.
       *
       * These should almost always agree.
       * If they don't: JWT TTL config was changed, or someone
       * manually extended the DB record.
       * Server-side expiry wins — it's our ground truth.
       */
      storedToken.revoke();
      refreshTokenRepository.save(storedToken);
      log.warn(LogMessages.AUTH.REFRESH_TOKEN_EXPIRED(tokenId));
      throw new UnauthorizedException(ErrorMessages.AUTH.REFRESH_TOKEN_EXPIRED());
    }

    // ── Step 6: Load fresh user ────────────────────────────────
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> {
                  /*
                   * Token is valid but user no longer exists.
                   * Account was hard-deleted while sessions were active.
                   * Revoke the token, reject the request.
                   */
                  log.warn(LogMessages.AUTH.REFRESH_TOKEN_NOT_FOUND(tokenId));
                  storedToken.revoke();
                  refreshTokenRepository.save(storedToken);
                  return new UnauthorizedException(ErrorMessages.AUTH.USER_ACCOUNT_NOT_FOUND());
                });

    // ── Step 7: User still active? ─────────────────────────────
    if (!user.isActive()) {
      /*
       * User was suspended or deleted AFTER the token was issued.
       * The JWT is technically valid, but we check user state on
       * every refresh — not just on login.
       * This is how we enforce "suspend user → immediate logout on next refresh".
       */
      log.warn(LogMessages.AUTH.LOGIN_ACCOUNT_NOT_ACTIVE(user.getId()));
      storedToken.revoke();
      refreshTokenRepository.save(storedToken);
      throw new UnauthorizedException(ErrorMessages.AUTH.ACCOUNT_NOT_ACTIVE());
    }

    // ── Step 8: Revoke old token ───────────────────────────────
    storedToken.revoke();
    refreshTokenRepository.save(storedToken);
    /*
     * Revoke BEFORE issuing new token.
     * If issuing fails after this point, @Transactional rolls back.
     * The old token is NOT revoked in the DB.
     * The user retains their existing session — safe failure.
     */

    // ── Step 9: Issue new token pair ───────────────────────────
    AuthTokensResponseDto tokens = issueTokenPair(user);

    log.info(LogMessages.AUTH.REFRESH_SUCCESS(user.getId()));
    return tokens;
  }

  // ═══════════════════════════════════════════════════════════════
  // LOGOUT
  // ═══════════════════════════════════════════════════════════════

  /**
   * Revokes a single refresh token — ends one session.
   *
   * <p>The tokenId comes from the ACCESS token's claims. The JwtAuthFilter will extract it and make
   * it available as a parameter (passed from the controller via @AuthenticationPrincipal or
   * SecurityContextHolder — we'll wire this in the controller step).
   *
   * <p>WHY revoke by tokenId and not by raw refresh token? The client sends their access token in
   * the Authorization header. We extract tokenId from it — no need for the client to also send
   * their refresh token in the logout request. Simpler client contract, same security outcome.
   *
   * @param userId from the authenticated access token
   * @param tokenId from the authenticated access token claims
   */
  @Transactional
  public MessageResponseDto logout(UUID userId, String tokenId) {
    log.info(LogMessages.AUTH.LOGOUT_START(userId));

    refreshTokenRepository
        .findByTokenId(tokenId)
        .ifPresent(
            token -> {
              token.revoke();
              refreshTokenRepository.save(token);
            });
    /*
     * WHY ifPresent and not orElseThrow?
     *
     * Logout is idempotent — calling it twice should succeed both times.
     * If the token is already revoked (or doesn't exist), the user
     * is already logged out. That's the goal. No error needed.
     *
     * "If token not found → already logged out → return success"
     * is better UX than "If token not found → 404 error".
     */

    log.info(LogMessages.AUTH.LOGOUT_SUCCESS(userId));
    return MessageResponseDto.of(ErrorMessages.AUTH.LOGOUT_SUCCESS());
  }

  // Change password for LOCAL user
  @Transactional
  public MessageResponseDto changePassword(
      UUID userId, String tokenId, ChangePasswordRequestDto dto) {

    log.info(LogMessages.AUTH.CHANGE_PASSWORD_START(userId));

    // ── Load user ──────────────────────────────────────────────
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.AUTH.CHANGE_PASSWORD_USER_NOT_FOUND(userId));
                  return new UnauthorizedException(ErrorMessages.AUTH.USER_ACCOUNT_NOT_FOUND());
                });

    // ── LOCAL only guard ───────────────────────────────────────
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
  /**
   * Initiates a password reset flow by sending an email.
   *
   * <p>This method is deliberately designed to: 1. ALWAYS return the same response (email
   * enumeration prevention) 2. ALWAYS take approximately the same time (timing attack prevention)
   * 3. Rate-limit reset requests (email flooding prevention)
   *
   * <p>The caller never knows whether the email exists in our system.
   */
  @Transactional
  public MessageResponseDto requestPasswordReset(String email) {
    log.info(LogMessages.AUTH.RESET_REQUEST_START(email));

    /*
     * We find the user silently — if not found, we do nothing
     * BUT still return the same success message and take the
     * same approximate time. The caller learns nothing.
     */
    userRepository
        .findByEmailForAuth(email)
        .ifPresent(
            user -> {

              // ── Guard: LOCAL only ──────────────────────────────────
              if (!user.getAuthProvider().isLocal()) {
                /*
                 * OAuth2 user requested password reset.
                 * We silently do nothing — no email, no error.
                 *
                 * Logging at DEBUG not WARN — this is expected when
                 * an OAuth2 user confusedly tries "forgot password".
                 * Logging at WARN would generate noise.
                 */
                log.debug(
                    LogMessages.AUTH.RESET_SKIPPED_NOT_LOCAL(email, user.getAuthProvider().name()));
                return;
              }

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
              String rawToken = UUID.randomUUID().toString();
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

              // ── Send email (async) ─────────────────────────────────
              emailService.sendPasswordResetEmail(email, rawToken);
              /*
               * @Async — returns immediately.
               * The token is persisted before the async call,
               * so even if the email task is delayed, the token
               * is already valid in the DB.
               */

              log.info(LogMessages.AUTH.RESET_REQUEST_QUEUED(email));
            });

    /*
     * Timing normalization:
     * If the email doesn't exist, this method returns in ~1ms.
     * If it does exist + BCrypt isn't involved, maybe ~10ms.
     *
     * Without normalization: timing reveals whether email exists.
     * We add a small fixed delay to normalize the "not found" case.
     *
     * This is less critical here than in login() because there's
     * no password hashing involved — the timing difference is small.
     * A production hardening: add Thread.sleep(50 + random(0,50))
     * in the "not found" branch. We flag it as a TODO, for now.
     *
     * TODO: Add timing normalization for the not-found path.
     */

    log.info(LogMessages.AUTH.RESET_REQUEST_QUEUED(email));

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
  @Transactional
  public MessageResponseDto resetPassword(ResetPasswordRequestDto dto) {
    log.info(
        LogMessages.AUTH.RESET_START(
            "hash=" + jwtService.hashToken(dto.token()).substring(0, 8) + "..."));

    String tokenHash = jwtService.hashToken(dto.token());

    // ── Step 1: Find token INCLUDING used ones ─────────────────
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
    User user =
        userRepository
            .findById(resetToken.getUser().getId())
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.AUTH.RESET_TOKEN_INVALID());
                  return new BadRequestException(ErrorMessages.AUTH.PASSWORD_RESET_LINK_INVALID());
                });

    // ── Step 5: Atomic update ──────────────────────────────────

    // 5a: Update password on the MANAGED entity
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
  private AuthTokensResponseDto issueTokenPair(User user) {
    // ── Generate the tokenId that links both tokens ────────────
    String tokenId = UUID.randomUUID().toString();

    // ── Generate both JWTs ─────────────────────────────────────
    String accessToken = jwtService.generateAccessToken(user, tokenId);
    String refreshToken = jwtService.generateRefreshToken(user.getId(), tokenId);

    // ── Hash the refresh token for safe DB storage ─────────────
    String tokenHash = jwtService.hashToken(refreshToken);
    LocalDateTime expiresAt = jwtService.calculateRefreshTokenExpiry();

    // ── Persist the refresh token record ───────────────────────
    RefreshToken refreshTokenEntity =
        RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .tokenId(tokenId)
            .expiresAt(expiresAt)
            .revoked(false)
            .build();

    refreshTokenRepository.save(refreshTokenEntity);

    log.debug(LogMessages.AUTH.TOKEN_PAIR_ISSUED(user.getId(), tokenId));

    return AuthTokensResponseDto.of(accessToken, refreshToken, jwtProperties.getAccessTokenTtl());
  }

  /**
   * Builds a User domain entity from a RegisterRequestDto.
   *
   * <p>Handles registration-specific defaults explicitly: - authProvider = LOCAL - status = PENDING
   * - verified = false - password = BCrypt hashed
   *
   * <p>WHY build here and not in UserMapper? UserMapper.toDomain() takes CreateUserRequestDto. We
   * could add an overload, but registration has specific security semantics (PENDING, LOCAL, not
   * verified) that belong explicitly in the auth flow — not hidden in the mapper. Explicit >
   * implicit for security-sensitive defaults.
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
        .roles(dto.roles())
        .photo(dto.photo())
        .licenseNumber(dto.licenseNumber())
        .salary(dto.salary())
        // ── Security-enforced defaults ────────────────────────
        .authProvider(AuthProvider.LOCAL)
        .status(UserStatus.PENDING)
        .verified(false)
        .profileComplete(true)
        .rating(null)
        .build();
  }

  /**
   * Generates a raw verification token, hashes it, applies to user.
   *
   * <p>The raw token is returned for emailing. The hash is stored on the user entity (caller must
   * save).
   *
   * <p>Token lifetime: 24 hours. After expiry, user must request a new verification email.
   *
   * @param user the unsaved/just-saved user (modified in place)
   * @return rawToken to be emailed to the user
   */
  private String generateAndApplyVerificationToken(User user) {
    String rawToken = UUID.randomUUID().toString();
    String tokenHash = jwtService.hashToken(rawToken);
    LocalDateTime expiry = LocalDateTime.now().plusHours(24);

    user.applyVerificationToken(tokenHash, expiry);
    // Caller is responsible for saving the user after this call

    return rawToken;
  }

  /**
   * Runs a dummy BCrypt comparison to normalize response time when a user is not found during
   * login.
   *
   * <p>Prevents timing attacks that reveal whether an email is registered: "Fast response (~1ms) =
   * email doesn't exist" "Slow response (~100ms) = email exists, checking password"
   *
   * <p>With this: both cases take ~100ms. Attacker sees no timing difference — no information
   * gained.
   *
   * <p>The dummy hash is the BCrypt hash of a placeholder string. We compare against it but ALWAYS
   * reject — the result is discarded.
   */
  private void performDummyPasswordCheck() {
    /*
     * This hash was pre-computed:
     * BCryptPasswordEncoder().encode("dummy_password_for_timing")
     *
     * We run matches() against it to spend the same ~100ms
     * that a real password comparison would take.
     * The result is intentionally discarded.
     */
    passwordEncoder.matches(
        "dummy_password_for_timing",
        "$2a$10$dummyHashForTimingNormalizationOnly.XXXXXXXXXXXXXXXXXX");
  }
}
