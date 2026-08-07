package com.example.RideConnect.infrastructure.queue;

import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.infrastructure.email.EmailJob;
import com.example.RideConnect.infrastructure.email.EmailService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "app.email-queue.worker.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class EmailQueueWorker {

  private final EmailQueuePort emailQueuePort;
  private final EmailService emailService;
  private final EmailQueueProperties properties;

  @Scheduled(fixedDelayString = "${app.email-queue.poll-interval-ms:3000}")
  public void processNext() {
    emailQueuePort.poll().ifPresent(this::process);
  }

  private void process(EmailJob job) {
    log.info(LogMessages.QUEUE.PROCESSING(job.type().name(), job.to()));
    try {
      dispatch(job);
      log.info(LogMessages.QUEUE.PROCESSED(job.type().name(), job.to()));
    } catch (Exception ex) {
      log.error(LogMessages.QUEUE.FAILED(job.type().name(), job.to(), ex.getMessage()), ex);
      handleFailure(job);
    }
  }

  private void dispatch(EmailJob job) {
    switch (job.type()) {
      case VERIFICATION ->
          emailService.sendVerificationEmail(
              job.to(), UUID.fromString(job.userId()), job.name(), job.token());
      case PASSWORD_RESET -> emailService.sendPasswordResetEmail(job.to(), job.name(), job.token());
    }
  }

  private void handleFailure(EmailJob job) {
    if (job.hasExceededMaxRetries(properties.getMaxRetries())) {
      emailQueuePort.deadLetter(job);
      return;
    }
    EmailJob retry = job.withNextRetry();
    emailQueuePort.enqueue(retry);
    log.warn(
        LogMessages.QUEUE.REQUEUED(
            job.type().name(), job.to(),
            retry.retryCount(), properties.getMaxRetries()));
  }
}
