package com.example.RideConnect.infrastructure.email;

import com.example.RideConnect.common.logging.LogMessages;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * EmailService — sends emails via JavaMailSender (SMTP).
 *
 * <p>All methods are @Async — they run in the emailTaskExecutor thread pool defined in AsyncConfig.
 * The calling thread (HTTP request handler) is never blocked waiting for SMTP.
 *
 * <p>Error handling strategy: - All exceptions are CAUGHT and LOGGED — never rethrown. - The user
 * already received their API response (201, 200, etc.). - A failed email does not retroactively
 * fail the HTTP operation. - If the email fails: the user will notice (no email arrives) and can
 * request a resend. The log gives us the failure reason.
 *
 * <p>When Redis is added: @Async methods here become queue enqueue operations. A worker process
 * picks up and sends. Durable — survives restarts. The method signatures and callers in AuthService
 * stay identical.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

  private final JavaMailSender mailSender;
  private final EmailTemplateService emailTemplateService;
  private final EmailProperties emailProperties;

  // VERIFICATION EMAIL
  @Async("emailTaskExecutor")
  public void sendVerificationEmail(String email, UUID userId, String name, String rawToken) {

    log.info(LogMessages.EMAIL.VERIFICATION_START(userId, email));

    try {
      String verificationLink = emailProperties.getVerificationUrl() + "?token=" + rawToken;

      String html = emailTemplateService.renderVerificationEmail(name, verificationLink);

      send(email, "Verify your email address — RideConnect", html);

      log.info(LogMessages.EMAIL.VERIFICATION_SENT(userId, email));

    } catch (Exception ex) {
      /*
       * Catch everything — SMTP errors, template errors, encoding errors.
       * Log at ERROR with the full stack trace so ops can diagnose.
       * Do NOT rethrow — the caller already returned a 200/201 response.
       */
      log.error(LogMessages.EMAIL.SEND_FAILED("verification", email, ex.getMessage()), ex);
    }
  }

  // PASSWORD RESET EMAIL
  @Async("emailTaskExecutor")
  public void sendPasswordResetEmail(String email, String name, String rawToken) {

    log.info(LogMessages.EMAIL.RESET_START(email));

    try {
      String resetLink = emailProperties.getResetUrl() + "?token=" + rawToken;

      String html = emailTemplateService.renderPasswordResetEmail(name, resetLink);

      send(email, "Reset your password — RideConnect", html);

      log.info(LogMessages.EMAIL.RESET_SENT(email));

    } catch (Exception ex) {
      log.error(LogMessages.EMAIL.SEND_FAILED("password-reset", email, ex.getMessage()), ex);
    }
  }

  // PRIVATE — SMTP SENDING
  /**
   * Sends an HTML email via JavaMailSender.
   *
   * <p>Extracted to avoid duplication between sendVerificationEmail and sendPasswordResetEmail —
   * both do identical SMTP mechanics. Only the recipient, subject, and HTML body differ.
   *
   * <p>MimeMessageHelper with multipart=true: Allows both HTML and a plain-text fallback in the
   * same message. We don't add a plain-text fallback here (TODO for a future step) but
   * multipart=true is still correct as some email clients use it to render HTML correctly.
   */
  private void send(String to, String subject, String html)
      throws MessagingException, UnsupportedEncodingException {

    MimeMessage message = mailSender.createMimeMessage();

    MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

    helper.setFrom(
        new InternetAddress(emailProperties.getFrom(), emailProperties.getFromName())
        /*
         * InternetAddress(address, personal) produces:
         *   "RideConnect <your.email@gmail.com>"
         * The display name appears in email clients instead of the raw address.
         * Much more professional than just the address.
         */
        );

    helper.setTo(to);
    helper.setSubject(subject);
    helper.setText(html, true); // true = isHtml

    mailSender.send(message);
  }
}
