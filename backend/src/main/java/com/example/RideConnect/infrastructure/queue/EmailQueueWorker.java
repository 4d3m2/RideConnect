package com.example.RideConnect.infrastructure.queue;

import com.example.RideConnect.infrastructure.email.EmailService;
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
  private final MailOutbox outbox;
  private final EmailService mail;

  @Scheduled(fixedDelayString = "${app.email-queue.poll-interval-ms:3000}")
  public void processNext() {
    outbox
        .claim()
        .ifPresent(
            job -> {
              try {
                outbox
                    .liveMessage(job)
                    .ifPresent(
                        message -> {
                          switch (job.type()) {
                            case VERIFICATION ->
                                mail.sendVerificationEmail(
                                    message.email(),
                                    job.account(),
                                    message.name(),
                                    message.token());
                            case PASSWORD_RESET ->
                                mail.sendPasswordResetEmail(
                                    message.email(), message.name(), message.token());
                          }
                        });
              } catch (RuntimeException failed) {
                log.warn("Mail delivery failed kind={} dead={}", job.type(), outbox.failed(job));
                return;
              }
              outbox.finish(job);
            });
  }
}
