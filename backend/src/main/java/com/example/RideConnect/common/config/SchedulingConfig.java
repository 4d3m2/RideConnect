package com.example.RideConnect.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * SchedulingConfig — enables @Scheduled and configures the scheduler thread pool.
 *
 * <p>WHY @EnableScheduling here and not on the main class?
 *
 * <p>Putting @EnableScheduling on the main class activates scheduling for the ENTIRE application
 * unconditionally. Keeping it in a dedicated config class means: - You can disable it by excluding
 * this config in tests - The intent is explicit — "this class owns scheduling" - Easier to add
 * environment-specific overrides later (e.g., disable scheduling in certain deployment modes)
 *
 * <p>WHY a custom TaskScheduler instead of the Spring default?
 *
 * <p>Spring's default scheduled executor is a SINGLE thread. - Job A runs for 2 minutes (large
 * cleanup) - Job B was scheduled to run at the same time - Job B waits until Job A finishes - If
 * Job A throws, Job B still waits for the next cycle
 *
 * <p>A thread pool with 2+ threads: - Jobs run concurrently - One slow job doesn't block others -
 * One failing job doesn't affect others
 *
 * <p>Pool size = 2 for now: - RefreshToken cleanup - PasswordResetToken cleanup Both can run
 * simultaneously without interfering. Add 1 thread per new scheduled job type.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

  @Bean
  public TaskScheduler taskScheduler() {
    ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    scheduler.setPoolSize(2);
    scheduler.setThreadNamePrefix("scheduled-task-");
    /*
     * Named threads appear in logs:
     * "scheduled-task-1 INFO TokenCleanupService - CLEANUP_JOB_START..."
     * Immediately tells you which thread ran the job.
     * Critical for debugging scheduled job overlaps.
     */
    scheduler.setWaitForTasksToCompleteOnShutdown(true);
    scheduler.setAwaitTerminationSeconds(60);
    /*
     * On graceful shutdown: wait up to 60 seconds for
     * in-progress cleanup jobs to finish.
     *
     * WHY 60 seconds (not 30 like email)?
     * A cleanup job touching 50,000 rows might take 10-30 seconds.
     * Email sending is fast — 30 seconds is enough.
     * Cleanup needs more runway to avoid interrupted deletes.
     *
     * An interrupted DELETE in the middle of 50k rows leaves
     * partial cleanup — not harmful (next run finishes it),
     * but wasteful. Better to let it complete.
     */
    scheduler.setErrorHandler(
        throwable -> {
          /*
           * Global error handler for ALL scheduled tasks.
           *
           * Default Spring behavior: log the exception and CONTINUE.
           * The job will run again at its next scheduled time.
           * This is correct — a failed cleanup run should not
           * crash the application or prevent future runs.
           *
           * We override the default to ensure structured logging
           * consistent with the rest of the application.
           */
          org.slf4j.LoggerFactory.getLogger(SchedulingConfig.class)
              .error(
                  "SCHEDULED_TASK_ERROR error={} type={}",
                  throwable.getMessage(),
                  throwable.getClass().getSimpleName(),
                  throwable);
        });
    scheduler.initialize();
    return scheduler;
  }
}
