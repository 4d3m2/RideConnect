package com.example.RideConnect.infrastructure.email;

import com.example.RideConnect.common.logging.LogMessages;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * EmailService — async email sending stub.
 *
 * <p>Current state: logs the email content instead of sending. This lets the entire auth flow work
 * in development without an SMTP server configured.
 *
 * <p>To activate real sending: 1. Add spring-boot-starter-mail dependency (already in pom.xml) 2.
 * Add mail config to application.yml 3. Inject JavaMailSender 4. Replace log.info() with
 * mailSender.send()
 *
 * <p>The @Async annotation and the callers in AuthService stay identical. Zero changes outside this
 * class.
 *
 * <p>Future upgrade path: When Redis is available, replace @Async + direct send with enqueueing a
 * job. AuthService calls emailService.sendX() — that call signature never changes regardless of the
 * underlying delivery mechanism.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

  @Async("emailTaskExecutor")
  public void sendVerificationEmail(String email, UUID userId, String rawToken) {
    log.info(LogMessages.EMAIL.VERIFICATION_START(userId, email));

    /*
     * TODO: Replace with real JavaMailSender implementation.
     *
     * String verificationLink =
     *   "http://localhost:3000/verify-email?token=" + rawToken;
     *
     * SimpleMailMessage message = new SimpleMailMessage();
     * message.setTo(email);
     * message.setSubject("Verify your email");
     * message.setText("Click to verify: " + verificationLink);
     * mailSender.send(message);
     */

    // Development stub — log the link so you can test the flow
    String verificationLink = "http://localhost:3000/verify-email?token=" + rawToken;

    log.info(LogMessages.EMAIL.VERIFICATION_STUB(userId, verificationLink));
    log.info(LogMessages.EMAIL.VERIFICATION_SENT(userId, email));
  }

  /**
   * Sends password reset email.
   *
   * <p>Stub for now — fully implemented in Step 8.
   *
   * @param email recipient
   * @param rawToken the un-hashed reset token
   */
  @Async("emailTaskExecutor")
  public void sendPasswordResetEmail(String email, String rawToken) {
    log.info(LogMessages.EMAIL.PASSWORD_RESET_START(email));

    String resetLink = "http://localhost:3000/reset-password?token=" + rawToken;

    // TODO: Replace with real send
    log.info(LogMessages.EMAIL.PASSWORD_RESET_STUB(resetLink));
    log.info(LogMessages.EMAIL.PASSWORD_RESET_SENT(email));
  }
}
