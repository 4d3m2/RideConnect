package com.example.RideConnect.infrastructure.queue;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.email-queue")
public class EmailQueueProperties {

  private String queueKey = "rideconnect:email:queue";
  private String deadLetterKey = "rideconnect:email:queue:dead";
  private int maxRetries = 3;
  private long pollIntervalMs = 1000;
  private Worker worker = new Worker();

  @Getter
  @Setter
  public static class Worker {
    private boolean enabled = true;
  }
}
