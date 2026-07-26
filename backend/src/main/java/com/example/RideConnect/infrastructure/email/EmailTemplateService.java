package com.example.RideConnect.infrastructure.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * EmailTemplateService — renders Thymeleaf HTML templates for emails.
 *
 * <p>Responsibility: template name + variables → HTML string. Nothing else — no sending, no SMTP,
 * no recipient logic.
 *
 * <p>WHY a separate service and not inline in EmailService? EmailService owns the SMTP concern
 * (send to this address). EmailTemplateService owns the rendering concern (produce this HTML). If
 * we switch from Thymeleaf to another templating library, only this class changes — EmailService is
 * untouched.
 */
@Slf4j
@Service
public class EmailTemplateService {

  private final SpringTemplateEngine emailTemplateEngine;

  public EmailTemplateService(
      @Qualifier("emailTemplateEngine") SpringTemplateEngine emailTemplateEngine) {
    this.emailTemplateEngine = emailTemplateEngine;
  }

  public String renderVerificationEmail(String name, String verificationLink) {
    Context context = new Context();
    context.setVariable("name", name);
    context.setVariable("verificationLink", verificationLink);
    return emailTemplateEngine.process("verification", context);
  }

  public String renderPasswordResetEmail(String name, String resetLink) {
    Context context = new Context();
    context.setVariable("name", name);
    context.setVariable("resetLink", resetLink);
    return emailTemplateEngine.process("password-reset", context);
  }
}
