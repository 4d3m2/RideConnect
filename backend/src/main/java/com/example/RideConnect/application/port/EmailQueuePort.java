package com.example.RideConnect.application.port;

import com.example.RideConnect.infrastructure.email.EmailJobType;
import java.util.UUID;

public interface EmailQueuePort {
  /** Stage mail in the account transaction. Return the proof for hashing only. */
  String enqueue(UUID account, EmailJobType type);
}
