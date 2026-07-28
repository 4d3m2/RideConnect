package com.example.RideConnect.common.config;

import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * EmailConfig — configures the dedicated Thymeleaf engine for email templates.
 *
 * <p>WHY a separate engine and not the Spring Boot auto-configured one?
 *
 * <p>We use thymeleaf-spring6 directly (not the starter) so there IS no auto-configured engine. We
 * define our own with exactly the settings we need for email: - Templates loaded from classpath:
 * templates/email/ - HTML mode (not TEXT or XML) - UTF-8 encoding - Caching enabled in production
 * (templates don't change at runtime)
 *
 * <p>This engine is @Bean-scoped and injected into EmailTemplateService. Nothing else in the
 * application touches it.
 */
@Configuration
public class EmailConfig {

  @Bean(name = "emailTemplateEngine")
  public SpringTemplateEngine emailTemplateEngine() {
    SpringTemplateEngine engine = new SpringTemplateEngine();
    engine.addTemplateResolver(emailTemplateResolver());
    return engine;
  }

  private ClassLoaderTemplateResolver emailTemplateResolver() {
    ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();

    resolver.setPrefix("templates/email/");
    /*
     * Resolves template names relative to the classpath.
     * process("verification") → classpath:templates/email/verification.html
     * This matches the file we put in:
     *   src/main/resources/templates/email/verification.html
     */

    resolver.setSuffix(".html");
    resolver.setTemplateMode(TemplateMode.HTML);
    resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
    resolver.setCacheable(true);
    /*
     * Cacheable = true: template is parsed once, cached in memory.
     * In development you might set this to false to see template
     * changes without restart. We leave it true — templates are
     * code, not data. Restart is appropriate for template changes.
     */
    resolver.setOrder(1);
    return resolver;
  }
}
