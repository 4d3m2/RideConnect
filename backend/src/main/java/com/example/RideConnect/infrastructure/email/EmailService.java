package com.example.RideConnect.infrastructure.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

  private final JavaMailSender mailSender;
  private final EmailTemplateService emailTemplateService;
  private final EmailProperties emailProperties;

  // VERIFICATION EMAIL
  public void sendVerificationEmail(String email, UUID userId, String name, String rawToken) {

    try {
      String verificationLink = emailProperties.getVerificationUrl() + "#token=" + rawToken;

      String html = emailTemplateService.renderVerificationEmail(name, verificationLink);

      send(email, "Verify your email address — RideConnect", html);

    } catch (Exception ex) {
      // Provider and renderer exceptions can contain the complete message.
      throw new IllegalStateException("Mail delivery failed");
    }
  }

  // PASSWORD RESET EMAIL
  public void sendPasswordResetEmail(String email, String name, String rawToken) {

    try {
      String resetLink = emailProperties.getResetUrl() + "#token=" + rawToken;

      String html = emailTemplateService.renderPasswordResetEmail(name, resetLink);

      send(email, "Reset your password — RideConnect", html);

    } catch (Exception ex) {
      // Provider and renderer exceptions can contain the complete message.
      throw new IllegalStateException("Mail delivery failed");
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
