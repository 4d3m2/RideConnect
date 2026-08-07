package com.example.RideConnect.infrastructure.queue;

import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.infrastructure.email.EmailJob;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisEmailQueue implements EmailQueuePort {

  private final StringRedisTemplate stringRedisTemplate;
  private final ObjectMapper objectMapper;
  private final EmailQueueProperties properties;

  @Override
  public void enqueue(EmailJob job) {
    try {
      String json = objectMapper.writeValueAsString(job);
      stringRedisTemplate.opsForList().leftPush(properties.getQueueKey(), json);
      log.info(LogMessages.QUEUE.ENQUEUED(job.type().name(), job.to()));

    } catch (JacksonException ex) {
      log.error("EMAIL_QUEUE_SERIALIZE_FAILED type={} email={}", job.type(), job.to(), ex);

    } catch (RedisConnectionFailureException ex) {
      log.error(
          "EMAIL_QUEUE_UNAVAILABLE type={} email={} error={}",
          job.type(),
          job.to(),
          ex.getMessage());
    }
  }

  @Override
  public Optional<EmailJob> poll() {
    try {
      String json = stringRedisTemplate.opsForList().rightPop(properties.getQueueKey());

      if (json == null) return Optional.empty();

      return Optional.of(objectMapper.readValue(json, EmailJob.class));

    } catch (RedisConnectionFailureException ex) {
      log.warn("EMAIL_QUEUE_POLL_UNAVAILABLE error={}", ex.getMessage());
      return Optional.empty();

    } catch (JacksonException ex) {
      log.error("EMAIL_QUEUE_DESERIALIZE_FAILED", ex);
      return Optional.empty();
    }
  }

  @Override
  public void deadLetter(EmailJob job) {
    try {
      String json = objectMapper.writeValueAsString(job);
      stringRedisTemplate.opsForList().leftPush(properties.getDeadLetterKey(), json);
      log.error(LogMessages.QUEUE.DEAD_LETTERED(job.type().name(), job.to(), job.retryCount()));

    } catch (Exception ex) {
      log.error("EMAIL_DEAD_LETTER_FAILED type={} email={}", job.type(), job.to(), ex);
    }
  }

  @Override
  public long size() {
    Long size = stringRedisTemplate.opsForList().size(properties.getQueueKey());
    return size != null ? size : 0;
  }
}
