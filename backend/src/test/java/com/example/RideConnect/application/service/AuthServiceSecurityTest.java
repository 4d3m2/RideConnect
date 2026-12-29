package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.AuthTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.ChangePasswordRequestDto;
import com.example.RideConnect.application.dto.request.ResetPasswordRequestDto;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.PasswordResetToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.email.EmailJobType;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import com.example.RideConnect.infrastructure.security.jwt.JwtProperties;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService — Security")
class AuthServiceSecurityTest {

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
  // CHANGE PASSWORD
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("changePassword()")
  class ChangePasswordTests {

    @Test
    @DisplayName("should change password and revoke all sessions")
    void shouldChangePasswordAndRevokeAllSessions() {
      // Arrange
      User user = aLocalUser();
      ChangePasswordRequestDto request = aChangePasswordRequest();

      when(userRepository.lockAccount(LOCAL_USER_ID)).thenReturn(Optional.of(user));
      when(userRepository.findSessionUser(LOCAL_USER_ID, TOKEN_ID)).thenReturn(Optional.of(user));
      when(passwordEncoder.matches(request.currentPassword(), user.getPassword())).thenReturn(true);
      when(passwordEncoder.encode(request.newPassword())).thenReturn("$2a$10$newHashedPassword");
      when(userRepository.save(user)).thenReturn(user);
      when(refreshTokenRepository.revokeAllForUser(LOCAL_USER_ID)).thenReturn(2);

      // Act
      MessageResponseDto result = authService.changePassword(LOCAL_USER_ID, TOKEN_ID, request);

      // Assert
      assertThat(result.message()).contains("log in again");

      // Password must be updated
      verify(userRepository).save(argThat(u -> u.getPassword().equals("$2a$10$newHashedPassword")));

      /*
       * CRITICAL: all sessions must be revoked after password change.
       * If this doesn't fire, an attacker with a stolen session
       * keeps access even after the password is changed.
       */
      verify(refreshTokenRepository).revokeAllForUser(LOCAL_USER_ID);
    }

    @Test
    @DisplayName("should throw BadRequestException when current password is wrong")
    void shouldThrowWhenCurrentPasswordIsWrong() {
      // Arrange
      User user = aLocalUser();
      when(userRepository.lockAccount(LOCAL_USER_ID)).thenReturn(Optional.of(user));
      when(userRepository.findSessionUser(LOCAL_USER_ID, TOKEN_ID)).thenReturn(Optional.of(user));
      when(passwordEncoder.matches(anyString(), eq(user.getPassword()))).thenReturn(false);

      // Act + Assert
      assertThatThrownBy(
              () -> authService.changePassword(LOCAL_USER_ID, TOKEN_ID, aChangePasswordRequest()))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("incorrect");

      // Password must NOT be updated
      verify(userRepository, never()).save(any());
      // Sessions must NOT be revoked
      verify(refreshTokenRepository, never()).revokeAllForUser(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when OAuth2 user tries to change password")
    void shouldThrowForOAuth2User() {
      // Arrange
      User oauthUser = anOAuth2User();
      when(userRepository.lockAccount(OAUTH2_USER_ID)).thenReturn(Optional.of(oauthUser));
      when(userRepository.findSessionUser(OAUTH2_USER_ID, TOKEN_ID))
          .thenReturn(Optional.of(oauthUser));

      // Act + Assert
      assertThatThrownBy(
              () -> authService.changePassword(OAUTH2_USER_ID, TOKEN_ID, aChangePasswordRequest()))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("operation requires a local");

      // No password work should happen at all
      verify(passwordEncoder, never()).matches(any(), any());
      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // REQUEST PASSWORD RESET
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("requestPasswordReset()")
  class RequestPasswordResetTests {

    @Test
    @DisplayName("should send reset email when email exists")
    void shouldSendEmailWhenUserExists() {
      // Arrange
      User user = aLocalUser();
      when(userRepository.findByEmailForAuth(user.getEmail())).thenReturn(Optional.of(user));
      when(passwordResetTokenRepository.countActiveTokensByUser(LOCAL_USER_ID)).thenReturn(0L);
      when(jwtService.hashToken(anyString())).thenReturn(RESET_TOKEN_HASH);
      when(passwordResetTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

      // Act
      MessageResponseDto result = authService.requestPasswordReset(user.getEmail());

      // Assert — always the same safe message
      assertThat(result.message()).contains("If an account");

      verify(passwordResetTokenRepository).save(any(PasswordResetToken.class));
      verify(emailQueuePort)
          .enqueue(
              argThat(
                  job ->
                      job.to().equals(user.getEmail())
                          && job.name().equals(user.getName())
                          && job.type() == EmailJobType.PASSWORD_RESET));
    }

    @Test
    @DisplayName("should return identical response when email does not exist")
    void shouldReturnSameResponseWhenEmailNotFound() {
      // Arrange
      when(userRepository.findByEmailForAuth("ghost@example.com")).thenReturn(Optional.empty());

      // Act
      MessageResponseDto result = authService.requestPasswordReset("ghost@example.com");

      // Assert
      assertThat(result.message())
          .as("Response must be identical to prevent email enumeration")
          .contains("If an account");

      /*
       * CRITICAL: no email must be sent, no token created.
       * AND the response message must match the "found" case exactly.
       *
       * If these messages differ, an attacker can enumerate emails.
       * This test directly verifies enumeration prevention.
       */
      verify(passwordResetTokenRepository, never()).save(any());
      verify(emailQueuePort, never()).enqueue(any());
    }

    @Test
    @DisplayName("should silently skip when OAuth2 user requests reset")
    void shouldSilentlySkipForOAuth2User() {
      // Arrange
      User oauthUser = anOAuth2User();
      when(userRepository.findByEmailForAuth(oauthUser.getEmail()))
          .thenReturn(Optional.of(oauthUser));

      // Act
      MessageResponseDto result = authService.requestPasswordReset(oauthUser.getEmail());

      // Assert — same response, silently dropped
      assertThat(result.message()).contains("If an account");
      verify(emailQueuePort, never()).enqueue(any());
      verify(passwordResetTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("should silently skip when rate limit exceeded")
    void shouldSilentlySkipWhenRateLimitExceeded() {
      // Arrange
      User user = aLocalUser();
      when(userRepository.findByEmailForAuth(user.getEmail())).thenReturn(Optional.of(user));
      when(passwordResetTokenRepository.countActiveTokensByUser(LOCAL_USER_ID))
          .thenReturn(3L); // at the limit

      // Act
      MessageResponseDto result = authService.requestPasswordReset(user.getEmail());

      // Assert — still the same safe message
      assertThat(result.message()).contains("If an account");

      /*
       * Rate limit silently drops the request.
       * The response is identical to a successful request.
       * An attacker can't use rate limit errors to enumerate emails.
       */
      verify(emailQueuePort, never()).enqueue(any());
      verify(passwordResetTokenRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // RESET PASSWORD
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("resetPassword()")
  class ResetPasswordTests {

    @Test
    @DisplayName("should reset password atomically")
    void shouldResetPasswordAtomically() {
      // Arrange
      User user = aLocalUser();
      PasswordResetToken resetToken = aValidResetToken(user);
      String rawToken = "valid-raw-token";

      when(jwtService.hashToken(rawToken)).thenReturn(RESET_TOKEN_HASH);
      when(userRepository.lockResetOwner(RESET_TOKEN_HASH)).thenReturn(Optional.of(user));
      when(passwordResetTokenRepository.findByHashIncludingUsed(RESET_TOKEN_HASH))
          .thenReturn(Optional.of(resetToken));

      when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$newHash");
      when(userRepository.save(user)).thenReturn(user);
      when(passwordResetTokenRepository.save(resetToken)).thenReturn(resetToken);
      when(refreshTokenRepository.revokeAllForUser(user.getId())).thenReturn(1);

      // Act
      MessageResponseDto result =
          authService.resetPassword(new ResetPasswordRequestDto(rawToken, "NewSecure@123"));

      // Assert
      assertThat(result.message()).contains("successfully");

      // All three atomic operations must have occurred:

      // 1. Password updated
      verify(userRepository).save(argThat(u -> u.getPassword().equals("$2a$10$newHash")));

      // 2. Token marked used
      assertThat(resetToken.isUsed())
          .as("Reset token must be marked used after successful reset")
          .isTrue();
      verify(passwordResetTokenRepository).save(resetToken);

      // 3. All sessions revoked
      verify(refreshTokenRepository).revokeAllForUser(user.getId());
    }

    @Test
    @DisplayName("should throw when token not found")
    void shouldThrowWhenTokenNotFound() {
      when(jwtService.hashToken(anyString())).thenReturn(RESET_TOKEN_HASH);
      when(userRepository.lockResetOwner(RESET_TOKEN_HASH)).thenReturn(Optional.of(aLocalUser()));
      when(passwordResetTokenRepository.findByHashIncludingUsed(RESET_TOKEN_HASH))
          .thenReturn(Optional.empty());

      assertThatThrownBy(
              () -> authService.resetPassword(new ResetPasswordRequestDto("bad-token", "NewP@ss1")))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("invalid or has expired");

      verify(userRepository, never()).save(any());
      verify(refreshTokenRepository, never()).revokeAllForUser(any());
    }

    @Test
    @DisplayName("should trigger nuclear option and throw when used token is replayed")
    void shouldTriggerNuclearOptionOnTokenReuse() {
      // Arrange
      User user = aLocalUser();
      PasswordResetToken usedToken = aUsedResetToken(user);

      when(jwtService.hashToken(anyString())).thenReturn(RESET_TOKEN_HASH);
      when(userRepository.lockResetOwner(RESET_TOKEN_HASH)).thenReturn(Optional.of(aLocalUser()));
      when(passwordResetTokenRepository.findByHashIncludingUsed(RESET_TOKEN_HASH))
          .thenReturn(Optional.of(usedToken));
      when(refreshTokenRepository.revokeAllForUser(user.getId())).thenReturn(2);

      // Act + Assert
      assertThatThrownBy(
              () ->
                  authService.resetPassword(
                      new ResetPasswordRequestDto("replayed-token", "NewP@ss1")))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("invalid or has expired");
      /*
       * Same message as "not found" — intentional.
       * An attacker can't tell the difference between:
       *   "token doesn't exist"
       *   "token was already used"
       * Both are the same opaque failure.
       */

      // Nuclear option must fire
      verify(refreshTokenRepository).revokeAllForUser(user.getId());

      // Password must NOT be updated
      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw when token is expired")
    void shouldThrowWhenTokenExpired() {
      // Arrange
      User user = aLocalUser();
      PasswordResetToken expiredToken = anExpiredResetToken(user);

      when(jwtService.hashToken(anyString())).thenReturn(RESET_TOKEN_HASH);
      when(userRepository.lockResetOwner(RESET_TOKEN_HASH)).thenReturn(Optional.of(aLocalUser()));
      when(passwordResetTokenRepository.findByHashIncludingUsed(RESET_TOKEN_HASH))
          .thenReturn(Optional.of(expiredToken));

      // Act + Assert
      assertThatThrownBy(
              () ->
                  authService.resetPassword(
                      new ResetPasswordRequestDto("expired-token", "NewP@ss1")))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("invalid or has expired");

      // No nuclear option for simple expiry — not a security event
      verify(refreshTokenRepository, never()).revokeAllForUser(any());
      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // ENUMERATION PREVENTION — Cross-cutting
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("Enumeration Prevention")
  class EnumerationPreventionTests {

    @Test
    @DisplayName("login: wrong email and wrong password return identical exceptions")
    void loginErrorsAreIdentical() {
      // Arrange — wrong email path
      when(userRepository.findByEmailForAuth("nobody@x.com")).thenReturn(Optional.empty());
      when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

      // Arrange — wrong password path
      User user = aLocalUser();
      when(userRepository.findByEmailForAuth(user.getEmail())).thenReturn(Optional.of(user));
      when(passwordEncoder.matches(anyString(), eq(user.getPassword()))).thenReturn(false);

      // Act
      Throwable wrongEmail =
          catchThrowable(() -> authService.login(aLoginRequestWith("nobody@x.com", "p")));
      Throwable wrongPassword =
          catchThrowable(() -> authService.login(aLoginRequestWith(user.getEmail(), "p")));

      // Assert — same type, same message
      assertThat(wrongEmail).isInstanceOf(UnauthorizedException.class);
      assertThat(wrongPassword).isInstanceOf(UnauthorizedException.class);
      assertThat(wrongEmail.getMessage())
          .as("Enumeration prevention: identical messages for wrong email and wrong password")
          .isEqualTo(wrongPassword.getMessage());
    }

    @Test
    @DisplayName("requestPasswordReset: existing and non-existing email return identical responses")
    void resetRequestResponsesAreIdentical() {
      // Existing email path
      User user = aLocalUser();
      when(userRepository.findByEmailForAuth(user.getEmail())).thenReturn(Optional.of(user));
      when(passwordResetTokenRepository.countActiveTokensByUser(any())).thenReturn(0L);
      when(jwtService.hashToken(anyString())).thenReturn(RESET_TOKEN_HASH);
      when(passwordResetTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

      // Non-existing email path
      when(userRepository.findByEmailForAuth("ghost@x.com")).thenReturn(Optional.empty());

      // Act
      MessageResponseDto existingEmailResponse = authService.requestPasswordReset(user.getEmail());
      MessageResponseDto missingEmailResponse = authService.requestPasswordReset("ghost@x.com");

      // Assert — identical messages
      assertThat(existingEmailResponse.message())
          .as("Enumeration prevention: same response for existing and non-existing emails")
          .isEqualTo(missingEmailResponse.message());
    }
  }
}
