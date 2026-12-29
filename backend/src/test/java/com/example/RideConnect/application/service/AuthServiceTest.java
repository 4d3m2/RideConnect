package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.AuthTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.email.EmailJobType;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import com.example.RideConnect.infrastructure.security.jwt.JwtProperties;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import com.example.RideConnect.infrastructure.security.jwt.TokenClaims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private RefreshTokenRepository refreshTokenRepository;
  @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
  @Mock private UserMapper userMapper;
  @Mock private JwtService jwtService;
  @Mock private JwtProperties jwtProperties;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private EmailQueuePort emailQueuePort;

  @InjectMocks private AuthService authService;

  // ═══════════════════════════════════════════════════════════════
  // REGISTER
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("register()")
  class RegisterTests {
    @Test
    @DisplayName("should register successfully and send verification email")
    void shouldRegisterSuccessfully() {
      // Arrange
      RegisterRequestDto request = aRegisterRequest();
      User savedUser = aLocalUser();

      when(userRepository.existsByEmail(request.email())).thenReturn(false);
      when(userRepository.existsByCin(request.cin())).thenReturn(false);
      when(passwordEncoder.encode(request.password())).thenReturn("$2a$10$hashedpassword");
      when(userRepository.save(any(User.class))).thenReturn(savedUser);
      when(jwtService.hashToken(anyString())).thenReturn(TOKEN_HASH);

      // Act
      MessageResponseDto result = authService.register(request);

      // Assert
      assertThat(result.message()).contains("verify your account");

      /*
       * Verify save was called TWICE:
       *   1st: persist the new user (get the generated ID)
       *   2nd: persist the verification token hash + expiry
       */
      verify(userRepository, times(2)).save(any(User.class));

      /*
       * Verify email was sent — @Async so we verify the call,
       * not the result. The async execution is not our concern here.
       */
      verify(emailQueuePort)
          .enqueue(
              argThat(
                  job ->
                      job.to().equals(savedUser.getEmail())
                          && job.name().equals(savedUser.getName())
                          && job.type() == EmailJobType.VERIFICATION));
    }

    @Test
    @DisplayName("should throw BadRequestException when email already registered")
    void shouldThrowWhenEmailExists() {
      // Arrange
      RegisterRequestDto request = aRegisterRequest();
      when(userRepository.existsByEmail(request.email())).thenReturn(true);

      // Act + Assert
      assertThatThrownBy(() -> authService.register(request))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("Email already registered")
          .hasMessageNotContaining(request.email());

      // Fail fast — CIN check should never run
      verify(userRepository, never()).existsByCin(any());
      verify(userRepository, never()).save(any());
      verify(emailQueuePort, never()).enqueue(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when CIN already registered")
    void shouldThrowWhenCinExists() {
      // Arrange
      RegisterRequestDto request = aRegisterRequest();
      when(userRepository.existsByEmail(request.email())).thenReturn(false);
      when(userRepository.existsByCin(request.cin())).thenReturn(true);

      // Act + Assert
      assertThatThrownBy(() -> authService.register(request))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("CIN already registered")
          .hasMessageNotContaining(request.cin());

      verify(userRepository, never()).save(any());
      verify(emailQueuePort, never()).enqueue(any());
    }

    @Test
    @DisplayName("should set status PENDING and verified false on new user")
    void shouldCreateUserAsPending() {
      // Arrange
      RegisterRequestDto request = aRegisterRequest();
      when(userRepository.existsByEmail(any())).thenReturn(false);
      when(userRepository.existsByCin(any())).thenReturn(false);
      when(passwordEncoder.encode(any())).thenReturn("$2a$10$hash");
      when(jwtService.hashToken(anyString())).thenReturn(TOKEN_HASH);

      // Capture the User entity passed to save()
      ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
      when(userRepository.save(userCaptor.capture()))
          .thenAnswer(
              inv -> {
                User captured = inv.getArgument(0);
                if (captured.getId() == null) captured.setId(LOCAL_USER_ID);
                return captured;
              });

      // Act
      authService.register(request);

      // Assert — first save() captures the newly built user
      User capturedUser = userCaptor.getAllValues().get(0);
      assertThat(capturedUser.getStatus())
          .as("New users must start as PENDING")
          .isEqualTo(com.example.RideConnect.domain.enums.UserStatus.PENDING);
      assertThat(capturedUser.isVerified()).as("New users must not be verified").isFalse();
      assertThat(capturedUser.getAuthProvider())
          .as("Credential registration must be LOCAL")
          .isEqualTo(com.example.RideConnect.domain.enums.AuthProvider.LOCAL);
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // VERIFY EMAIL
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("verifyEmail()")
  class VerifyEmailTests {

    @Test
    @DisplayName("should activate account on valid token")
    void shouldActivateAccountOnValidToken() {
      // Arrange
      String rawToken = "raw-verification-token";
      User pending = aPendingUserWithVerificationToken();

      when(jwtService.hashToken(rawToken)).thenReturn(TOKEN_HASH);
      when(userRepository.findByVerificationTokenHash(TOKEN_HASH)).thenReturn(Optional.of(pending));
      when(userRepository.save(pending)).thenReturn(pending);

      // Act
      MessageResponseDto result = authService.verifyEmail(rawToken);

      // Assert
      assertThat(result.message()).contains("verified");

      /*
       * Verify the domain method was called — user.activate()
       * sets status=ACTIVE, verified=true, clears token.
       * We assert on the entity state directly.
       */
      assertThat(pending.isVerified()).isTrue();
      assertThat(pending.getStatus())
          .isEqualTo(com.example.RideConnect.domain.enums.UserStatus.ACTIVE);
      assertThat(pending.getVerificationTokenHash()).isNull();

      verify(userRepository).save(pending);
    }

    @Test
    @DisplayName("should throw BadRequestException when token not found")
    void shouldThrowWhenTokenNotFound() {
      // Arrange
      when(jwtService.hashToken(anyString())).thenReturn(TOKEN_HASH);
      when(userRepository.findByVerificationTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

      // Act + Assert
      assertThatThrownBy(() -> authService.verifyEmail("unknown-token"))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("invalid or has expired");

      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when token is expired")
    void shouldThrowWhenTokenExpired() {
      // Arrange
      User userWithExpiredToken = aPendingUserWithExpiredToken();

      when(jwtService.hashToken(anyString())).thenReturn(TOKEN_HASH);
      when(userRepository.findByVerificationTokenHash(TOKEN_HASH))
          .thenReturn(Optional.of(userWithExpiredToken));

      // Act + Assert
      assertThatThrownBy(() -> authService.verifyEmail("expired-token"))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("invalid or has expired");

      // Domain rejected it — save should not run
      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // LOGIN
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("login()")
  class LoginTests {

    @Test
    @DisplayName("should login successfully and return token pair")
    void shouldLoginSuccessfully() {
      // Arrange
      LoginRequestDto request = aLoginRequest();
      User user = aLocalUser();

      when(userRepository.findByEmailForAuth(request.email())).thenReturn(Optional.of(user));
      when(passwordEncoder.matches(request.password(), user.getPassword())).thenReturn(true);
      when(jwtService.generateAccessToken(eq(user), anyString())).thenReturn(RAW_ACCESS_TOKEN);
      when(jwtService.generateRefreshToken(eq(user.getId()), anyString()))
          .thenReturn(RAW_REFRESH_TOKEN);
      when(jwtService.hashToken(RAW_REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
      when(jwtService.calculateRefreshTokenExpiry()).thenReturn(LocalDateTime.now().plusDays(7));
      when(refreshTokenRepository.save(any(RefreshToken.class)))
          .thenAnswer(inv -> inv.getArgument(0));

      // Act
      AuthResult result = authService.login(request);

      // Assert
      assertThat(result.accessToken()).isEqualTo(RAW_ACCESS_TOKEN);
      assertThat(result.refreshToken()).isEqualTo(RAW_REFRESH_TOKEN);
      assertThat(result.user()).isEqualTo(user);
      // Verify refresh token was persisted
      verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("should throw UnauthorizedException when user not found")
    void shouldThrowWhenUserNotFound() {
      // Arrange
      LoginRequestDto request = aLoginRequestWith("nobody@example.com", "password");

      when(userRepository.findByEmailForAuth(request.email())).thenReturn(Optional.empty());
      when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
      /*
       * WHY mock passwordEncoder here?
       * performDummyPasswordCheck() runs when user is not found.
       * It calls passwordEncoder.matches() with a dummy hash.
       * Without this mock, Mockito would use the default (false)
       * but we want to explicitly verify the call was made —
       * it proves timing normalization is executing.
       */

      // Act + Assert
      assertThatThrownBy(() -> authService.login(request))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessage("Invalid email or password.");

      /*
       * CRITICAL TEST: verify dummy password check ran.
       * This is the timing normalization — if it doesn't run,
       * response time reveals whether the email exists.
       * Absence of this verify() = silent security regression.
       */
      verify(passwordEncoder).matches(anyString(), anyString());
    }

    @Test
    @DisplayName("should throw UnauthorizedException when password is wrong")
    void shouldThrowWhenPasswordWrong() {
      // Arrange
      User user = aLocalUser();
      when(userRepository.findByEmailForAuth(user.getEmail())).thenReturn(Optional.of(user));
      when(passwordEncoder.matches(anyString(), eq(user.getPassword()))).thenReturn(false);

      // Act + Assert
      assertThatThrownBy(() -> authService.login(aLoginRequestWith(user.getEmail(), "WrongP@ss1")))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessage("Invalid email or password.");
      /*
       * SAME message as "user not found" — intentional.
       * If this message was different, the test would catch
       * an enumeration vulnerability.
       * Verifying the exact message text IS a security assertion.
       */
    }

    @Test
    @DisplayName("should throw BadRequestException when PENDING user tries to login")
    void shouldThrowWhenUserIsPending() {
      // Arrange
      User pending = aPendingUser();
      when(userRepository.findByEmailForAuth(pending.getEmail())).thenReturn(Optional.of(pending));
      when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

      // Act + Assert
      assertThatThrownBy(
              () -> authService.login(aLoginRequestWith(pending.getEmail(), "SecureP@ss1")))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("verify your email");

      // No tokens should be issued for PENDING users
      verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when OAuth2 user tries credential login")
    void shouldThrowWhenOAuth2UserTriesCredentialLogin() {
      // Arrange
      User oauthUser = anOAuth2User();
      when(userRepository.findByEmailForAuth(oauthUser.getEmail()))
          .thenReturn(Optional.of(oauthUser));

      // Act + Assert
      assertThatThrownBy(
              () -> authService.login(aLoginRequestWith(oauthUser.getEmail(), "anyP@ss1")))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("GOOGLE");
      /*
       * The error message names the provider.
       * This is intentional — user already knows their email
       * is registered (they registered with Google).
       * Not an enumeration risk — helpful UX instead.
       */

      // Timing check: dummy password should NOT run for OAuth2 conflict
      // (we detect provider BEFORE password check)
      verify(passwordEncoder, never()).matches(anyString(), isNull());
      // No tokens issued
      verify(refreshTokenRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // REFRESH
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("refresh()")
  class RefreshTests {

    @Test
    @DisplayName("should rotate tokens successfully")
    void shouldRotateTokensSuccessfully() {
      // Arrange
      User user = aLocalUser();
      RefreshToken activeToken = anActiveRefreshToken(user);
      TokenClaims claims = new TokenClaims(LOCAL_USER_ID, TOKEN_ID);

      when(jwtService.verifyRefreshToken(RAW_REFRESH_TOKEN)).thenReturn(claims);
      when(refreshTokenRepository.findByTokenIdIncludingRevoked(TOKEN_ID))
          .thenReturn(Optional.of(activeToken));
      when(jwtService.hashToken(RAW_REFRESH_TOKEN))
          .thenReturn(TOKEN_HASH); // matches activeToken.tokenHash
      when(userRepository.findById(LOCAL_USER_ID)).thenReturn(Optional.of(user));
      when(jwtService.generateAccessToken(eq(user), anyString())).thenReturn(RAW_ACCESS_TOKEN);
      when(jwtService.generateRefreshToken(eq(LOCAL_USER_ID), anyString()))
          .thenReturn(RAW_REFRESH_TOKEN);
      when(jwtService.calculateRefreshTokenExpiry()).thenReturn(LocalDateTime.now().plusDays(7));
      when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

      // Act
      AuthResult result = authService.refresh(aRefreshRequest());

      // Assert
      assertThat(result.accessToken()).isEqualTo(RAW_ACCESS_TOKEN);

      /*
       * Verify the old token was revoked before new one issued.
       * Order matters — revoke first, issue second.
       * Captured by verifying save was called on the OLD token
       * with revoked=true, AND a NEW token entity was also saved.
       */
      assertThat(activeToken.isRevoked())
          .as("Old refresh token must be revoked after rotation")
          .isTrue();
      assertThat(activeToken.getRevokedAt())
          .as("RevokedAt must be set when token is revoked")
          .isNotNull();

      // Two saves: one for revoked old token, one for new token
      verify(refreshTokenRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("should throw UnauthorizedException when JWT is expired")
    void shouldThrowWhenJwtExpired() {
      // Arrange — simulate JJWT throwing ExpiredJwtException
      when(jwtService.verifyRefreshToken(anyString())).thenThrow(mock(ExpiredJwtException.class));

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessageContaining("expired");

      verify(refreshTokenRepository, never()).findByTokenIdIncludingRevoked(any());
    }

    @Test
    @DisplayName("should throw UnauthorizedException when JWT is malformed")
    void shouldThrowWhenJwtMalformed() {
      // Arrange
      when(jwtService.verifyRefreshToken(anyString()))
          .thenThrow(new MalformedJwtException("bad token"));

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessageContaining("Invalid");
    }

    @Test
    @DisplayName("should trigger nuclear option when revoked token is replayed")
    void shouldTriggerNuclearOptionOnTokenReuse() {
      // Arrange
      User user = aLocalUser();
      RefreshToken revokedToken = aRevokedRefreshToken(user);
      TokenClaims claims = new TokenClaims(LOCAL_USER_ID, TOKEN_ID);

      when(jwtService.verifyRefreshToken(RAW_REFRESH_TOKEN)).thenReturn(claims);
      when(refreshTokenRepository.findByTokenIdIncludingRevoked(TOKEN_ID))
          .thenReturn(Optional.of(revokedToken));
      when(refreshTokenRepository.revokeAllForUser(LOCAL_USER_ID))
          .thenReturn(3); // 3 sessions killed

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessageContaining("Security event");

      /*
       * CRITICAL: nuclear option must have fired.
       * revokeAllForUser() must be called — this is the
       * security guarantee this entire architecture depends on.
       * Absence of this verify() = silent security regression.
       */
      verify(refreshTokenRepository).revokeAllForUser(LOCAL_USER_ID);

      // No new tokens must be issued
      verify(jwtService, never()).generateAccessToken(any(), any());
      verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("should trigger nuclear option on hash mismatch")
    void shouldTriggerNuclearOptionOnHashMismatch() {
      // Arrange
      User user = aLocalUser();
      RefreshToken activeToken = anActiveRefreshToken(user);
      // activeToken.tokenHash = TOKEN_HASH ("aaa...64 chars")

      TokenClaims claims = new TokenClaims(LOCAL_USER_ID, TOKEN_ID);

      when(jwtService.verifyRefreshToken(RAW_REFRESH_TOKEN)).thenReturn(claims);
      when(refreshTokenRepository.findByTokenIdIncludingRevoked(TOKEN_ID))
          .thenReturn(Optional.of(activeToken));
      when(jwtService.hashToken(RAW_REFRESH_TOKEN)).thenReturn("different" + "f".repeat(57));
      // ↑ Hash doesn't match what's in the DB — tampered token
      when(refreshTokenRepository.revokeAllForUser(LOCAL_USER_ID)).thenReturn(1);

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessageContaining("Security event");

      verify(refreshTokenRepository).revokeAllForUser(LOCAL_USER_ID);
      verify(jwtService, never()).generateAccessToken(any(), any());
    }

    @Test
    @DisplayName("should reject when token not found in DB")
    void shouldThrowWhenTokenNotInDatabase() {
      // Arrange
      TokenClaims claims = new TokenClaims(LOCAL_USER_ID, TOKEN_ID);
      when(jwtService.verifyRefreshToken(RAW_REFRESH_TOKEN)).thenReturn(claims);
      when(refreshTokenRepository.findByTokenIdIncludingRevoked(TOKEN_ID))
          .thenReturn(Optional.empty());

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class);

      // Nuclear option should NOT fire for "not found" —
      // we don't even have a userId to revoke against
      verify(refreshTokenRepository, never()).revokeAllForUser(any());
    }

    @Test
    @DisplayName("should reject and revoke when user is no longer active")
    void shouldRejectWhenUserIsNotActive() {
      // Arrange
      User suspended = aSuspendedUser();
      RefreshToken activeToken = anActiveRefreshToken(suspended);
      TokenClaims claims = new TokenClaims(LOCAL_USER_ID, TOKEN_ID);

      when(jwtService.verifyRefreshToken(RAW_REFRESH_TOKEN)).thenReturn(claims);
      when(refreshTokenRepository.findByTokenIdIncludingRevoked(TOKEN_ID))
          .thenReturn(Optional.of(activeToken));
      when(jwtService.hashToken(RAW_REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
      when(userRepository.findById(LOCAL_USER_ID)).thenReturn(Optional.of(suspended));

      // Act + Assert
      assertThatThrownBy(() -> authService.refresh(aRefreshRequest()))
          .isInstanceOf(UnauthorizedException.class)
          .hasMessageContaining("not active");

      // This specific token should be revoked
      verify(refreshTokenRepository).save(argThat(RefreshToken::isRevoked));
      // But NOT all tokens — only the one presented
      verify(refreshTokenRepository, never()).revokeAllForUser(any());
      // No new tokens issued
      verify(jwtService, never()).generateAccessToken(any(), any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // LOGOUT
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("logout()")
  class LogoutTests {

    @Test
    @DisplayName("should revoke the token and return success")
    void shouldLogoutSuccessfully() {
      // Arrange
      User user = aLocalUser();
      RefreshToken token = anActiveRefreshToken(user);

      when(refreshTokenRepository.findByTokenId(TOKEN_ID)).thenReturn(Optional.of(token));
      when(refreshTokenRepository.save(token)).thenReturn(token);

      // Act
      MessageResponseDto result = authService.logout(LOCAL_USER_ID, TOKEN_ID);

      // Assert
      assertThat(result.message()).contains("Logged out");
      assertThat(token.isRevoked()).as("Token must be revoked on logout").isTrue();
      verify(refreshTokenRepository).save(token);
    }

    @Test
    @DisplayName("should succeed even when token not found — idempotent")
    void shouldSucceedWhenTokenAlreadyRevoked() {
      // Arrange
      when(refreshTokenRepository.findByTokenId(TOKEN_ID)).thenReturn(Optional.empty());
      /*
       * Token not found = already revoked or expired.
       * Logout is idempotent — calling it twice must not error.
       * This is a usability AND reliability requirement:
       *   - User double-clicks logout → both calls succeed
       *   - Token expired between request and logout → still succeeds
       */

      // Act + Assert — no exception thrown
      assertThatNoException().isThrownBy(() -> authService.logout(LOCAL_USER_ID, TOKEN_ID));

      verify(refreshTokenRepository, never()).save(any());
    }
  }
}
