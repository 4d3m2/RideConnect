package com.example.RideConnect.infrastructure.redis;

import com.example.RideConnect.common.logging.LogMessages;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

  private final StringRedisTemplate stringRedisTemplate;

  private static final String KEY_PREFIX = "rideconnect:rate:";

  private static final RedisScript<Long> RATE_LIMIT_SCRIPT =
      RedisScript.of(
          """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return current
            """,
          Long.class);

  public boolean isAllowed(String key, int limit, int windowSeconds, boolean failClosed) {
    String redisKey = KEY_PREFIX + key;

    try {
      Long count =
          stringRedisTemplate.execute(
              RATE_LIMIT_SCRIPT, List.of(redisKey), String.valueOf(windowSeconds));

      long current = count != null ? count : 0;

      if (current > limit) {
        log.warn(LogMessages.RATE_LIMIT.EXCEEDED(key));
        return false;
      }

      return true;

    } catch (RedisConnectionFailureException ex) {
      log.error(
          "RATE_LIMITER_UNAVAILABLE key={} failClosed={} error={}",
          redisKey,
          failClosed,
          ex.getMessage());
      return !failClosed;
    }
  }

  public long getRetryAfterSeconds(String key) {
    try {
      Long ttl = stringRedisTemplate.getExpire(KEY_PREFIX + key);
      return ttl != null && ttl > 0 ? ttl : 0;
    } catch (RedisConnectionFailureException ex) {
      return 0;
    }
  }
}
