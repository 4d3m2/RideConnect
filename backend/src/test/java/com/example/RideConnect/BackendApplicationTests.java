package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.application.dto.request.ResetPasswordRequestDto;
import com.example.RideConnect.infrastructure.queue.EmailQueueWorker;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource("classpath:application-test.properties")
class BackendApplicationTests {

  @Test
  void passwordsSupportLongPassphrasesAndLegacyHashes(
      @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder,
      @Autowired jakarta.validation.Validator validation) {
    String phrase = "é".repeat(70) + " end";
    var encoded = encoder.encode(phrase);
    assertThat(encoder.matches(phrase, encoded)).isTrue();
    assertThat(encoder.matches(phrase + " ", encoded)).isFalse();
    assertThat(
            encoder.matches(
                "synthetic",
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                    .encode("synthetic")))
        .isTrue();
    for (String input :
        java.util.List.of(
            "too short", "RideConnect example", "a".repeat(15), "x".repeat(128) + "y", phrase)) {
      var dto = new ResetPasswordRequestDto("token", input);
      assertThat(validation.validate(dto).isEmpty()).isEqualTo(input.equals(phrase));
    }
  }

  @Test
  void passwordLengthCountsCodePoints(@Autowired jakarta.validation.Validator validation) {
    var tooShort = new ResetPasswordRequestDto("token", "😀".repeat(13) + "x");
    var atLimit = new ResetPasswordRequestDto("token", "😀".repeat(127) + "x");
    assertThat(validation.validate(tooShort)).isNotEmpty();
    assertThat(validation.validate(atLimit)).isEmpty();
  }

  @Test
  void startsWithoutExternalServices(@Autowired ApplicationContext context) {
    assertThat(context.getBeansOfType(Flyway.class)).isEmpty();
    assertThat(context.getBeansOfType(EmailQueueWorker.class)).isEmpty();
    assertThat(context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks())
        .isEmpty();
    assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
        .startsWith("jdbc:h2:mem:");
  }
}
