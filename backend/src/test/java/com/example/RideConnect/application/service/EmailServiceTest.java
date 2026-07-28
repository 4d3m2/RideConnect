package com.example.RideConnect.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.example.RideConnect.infrastructure.email.EmailProperties;
import com.example.RideConnect.infrastructure.email.EmailService;
import com.example.RideConnect.infrastructure.email.EmailTemplateService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailService")
class EmailServiceTest {

  @Mock private JavaMailSender mailSender;
  @Mock private EmailTemplateService emailTemplateService;
  @Mock private EmailProperties emailProperties;

  @InjectMocks private EmailService emailService;

  /*
   * MimeMessage requires a JavaMail Session to construct.
   * We create a minimal session with no properties —
   * sufficient for the helper to populate fields and for
   * us to read them back in assertions.
   *
   * @BeforeEach ensures a fresh MimeMessage per test.
   */
  private MimeMessage mimeMessage;

  @BeforeEach
  void setUp() {
    mimeMessage = new MimeMessage(Session.getDefaultInstance(new Properties()));
    lenient().when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
    lenient().when(emailProperties.getFrom()).thenReturn("noreply@rideconnect.com");
    lenient().when(emailProperties.getFromName()).thenReturn("RideConnect");
  }

  // ═══════════════════════════════════════════════════════════════
  // VERIFICATION EMAIL
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("sendVerificationEmail()")
  class VerificationEmailTests {

    @Test
    @DisplayName("should send email with correct subject and recipient")
    void shouldSendVerificationEmail() throws Exception {
      // Arrange
      UUID userId = UUID.randomUUID();
      when(emailProperties.getVerificationUrl()).thenReturn("http://localhost:3000/verify-email");
      when(emailTemplateService.renderVerificationEmail(any(), any()))
          .thenReturn("<html>verification</html>");

      // Act
      /*
       * @Async is NOT active in unit tests with MockitoExtension.
       * The method runs synchronously — we can assert directly.
       */
      emailService.sendVerificationEmail("john@example.com", userId, "John", "raw-token-123");

      // Assert — verify send() was called with a MimeMessage
      ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
      verify(mailSender).send(messageCaptor.capture());

      MimeMessage sent = messageCaptor.getValue();
      assertThat(sent.getSubject()).contains("Verify your email address");
      assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("john@example.com");
    }

    @Test
    @DisplayName("should build verification link from token")
    void shouldBuildCorrectVerificationLink() {
      // Arrange
      UUID userId = UUID.randomUUID();
      String rawToken = "abc-123-def";

      when(emailProperties.getVerificationUrl()).thenReturn("http://localhost:3000/verify-email");
      when(emailTemplateService.renderVerificationEmail(
              eq("John"), eq("http://localhost:3000/verify-email?token=" + rawToken)))
          .thenReturn("<html>rendered</html>");

      // Act
      emailService.sendVerificationEmail("john@example.com", userId, "John", rawToken);

      // Assert — verify template was called with correct link
      verify(emailTemplateService)
          .renderVerificationEmail("John", "http://localhost:3000/verify-email?token=" + rawToken);
    }

    @Test
    @DisplayName("should not throw when mail sending fails — fault tolerant")
    void shouldNotThrowWhenSmtpFails() {
      // Arrange
      when(emailProperties.getVerificationUrl()).thenReturn("http://localhost:3000/verify-email");
      when(emailTemplateService.renderVerificationEmail(any(), any()))
          .thenReturn("<html>email</html>");
      doThrow(new org.springframework.mail.MailSendException("SMTP unavailable"))
          .when(mailSender)
          .send(any(MimeMessage.class));

      /*
       * CRITICAL: email failure must NOT propagate.
       * The caller (AuthService.register) already returned 200 to the user.
       * A failed email is logged and dropped — not a system failure.
       */
      assertThatNoException()
          .isThrownBy(
              () ->
                  emailService.sendVerificationEmail(
                      "john@example.com", UUID.randomUUID(), "John", "token"));
    }

    @Test
    @DisplayName("should not throw when template rendering fails")
    void shouldNotThrowWhenTemplateRenderingFails() {
      when(emailProperties.getVerificationUrl()).thenReturn("http://localhost:3000/verify-email");
      when(emailTemplateService.renderVerificationEmail(any(), any()))
          .thenThrow(new RuntimeException("Template not found"));

      assertThatNoException()
          .isThrownBy(
              () ->
                  emailService.sendVerificationEmail(
                      "john@example.com", UUID.randomUUID(), "John", "token"));

      // Nothing was sent — template failed before we got to send()
      verify(mailSender, never()).send(any(MimeMessage.class));
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // PASSWORD RESET EMAIL
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("sendPasswordResetEmail()")
  class PasswordResetEmailTests {

    @Test
    @DisplayName("should send email with correct subject and recipient")
    void shouldSendPasswordResetEmail() throws Exception {
      // Arrange
      when(emailProperties.getResetUrl()).thenReturn("http://localhost:3000/reset-password");
      when(emailTemplateService.renderPasswordResetEmail(any(), any()))
          .thenReturn("<html>reset</html>");

      // Act
      emailService.sendPasswordResetEmail("john@example.com", "John", "reset-token-456");

      // Assert
      ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
      verify(mailSender).send(captor.capture());

      MimeMessage sent = captor.getValue();
      assertThat(sent.getSubject()).contains("Reset your password");
      assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("john@example.com");
    }

    @Test
    @DisplayName("should build reset link from token")
    void shouldBuildCorrectResetLink() {
      // Arrange
      String rawToken = "reset-xyz-789";
      when(emailProperties.getResetUrl()).thenReturn("http://localhost:3000/reset-password");
      when(emailTemplateService.renderPasswordResetEmail(
              eq("Jane"), eq("http://localhost:3000/reset-password?token=" + rawToken)))
          .thenReturn("<html>rendered</html>");

      // Act
      emailService.sendPasswordResetEmail("jane@example.com", "Jane", rawToken);

      // Assert
      verify(emailTemplateService)
          .renderPasswordResetEmail(
              "Jane", "http://localhost:3000/reset-password?token=" + rawToken);
    }

    @Test
    @DisplayName("should not throw when mail sending fails — fault tolerant")
    void shouldNotThrowWhenSmtpFails() {
      when(emailProperties.getResetUrl()).thenReturn("http://localhost:3000/reset-password");
      when(emailTemplateService.renderPasswordResetEmail(any(), any()))
          .thenReturn("<html>email</html>");
      doThrow(new org.springframework.mail.MailSendException("SMTP down"))
          .when(mailSender)
          .send(any(MimeMessage.class));

      assertThatNoException()
          .isThrownBy(
              () -> emailService.sendPasswordResetEmail("john@example.com", "John", "token"));
    }
  }
}
