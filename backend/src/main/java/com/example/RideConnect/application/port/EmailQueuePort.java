package com.example.RideConnect.application.port;

import com.example.RideConnect.infrastructure.email.EmailJob;
import java.util.Optional;

public interface EmailQueuePort {
  void enqueue(EmailJob job);

  Optional<EmailJob> poll();

  void deadLetter(EmailJob job);

  long size();
}
