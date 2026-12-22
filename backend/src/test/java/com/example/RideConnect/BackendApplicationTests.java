package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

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
  void startsWithoutExternalServices(@Autowired ApplicationContext context) {
    assertThat(context.getBeansOfType(Flyway.class)).isEmpty();
    assertThat(context.getBeansOfType(EmailQueueWorker.class)).isEmpty();
    assertThat(context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks())
        .isEmpty();
    assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
        .startsWith("jdbc:h2:mem:");
  }
}
