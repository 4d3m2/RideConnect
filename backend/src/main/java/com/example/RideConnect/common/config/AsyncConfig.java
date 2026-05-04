package com.example.RideConnect.common.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * AsyncConfig — enables @Async and configures the thread pool. @EnableAsync activates Spring's
 * async processing proxy. Without this, @Async annotations are silently ignored — the method runs
 * synchronously with no error. Classic silent failure.
 *
 * <p>Thread pool sizing: corePoolSize = 2 → always-alive threads for email tasks maxPoolSize = 5 →
 * burst capacity queueCapacity = 100 → backlog before rejecting
 *
 * <p>For production: tune these based on email volume. For now: these values handle bursts without
 * starving the main pool.
 *
 * <p>When Redis is added: we'll replace this with a proper job queue. The @Async methods in
 * EmailService will just change their implementation — callers in AuthService stay identical.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

  @Bean(name = "emailTaskExecutor")
  public Executor emailTaskExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(5);
    executor.setQueueCapacity(100);
    executor.setThreadNamePrefix("email-async-");
    /*
     * Named threads appear in logs:
     * "email-async-1 INFO EmailService - EMAIL_SEND_START..."
     * Makes async email failures immediately identifiable.
     */
    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(30);
    /*
     * On app shutdown: wait up to 30 seconds for in-flight
     * email tasks to complete before killing threads.
     * Prevents emails being silently dropped on deployment.
     */
    executor.initialize();
    return executor;
  }
}
