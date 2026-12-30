package com.example.RideConnect.infrastructure.redis;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

  private static String digest(String input) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              java.security.MessageDigest.getInstance("SHA-256")
                  .digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public void check(String action, String identifier, int limit, int windowSeconds) {
    String key = action + ":" + digest(identifier);
    if (!isAllowed(key, limit, windowSeconds, true)) {
      long ttl = getRetryAfterSeconds(key);
      if (ttl < 0) throw new com.example.RideConnect.api.exception.LimiterUnavailableException();
      throw new com.example.RideConnect.api.exception.TooManyRequestsException(
          "Too many attempts. Please try again later.", Math.max(1, ttl));
    }
  }

  public boolean isAllowed(String key, int limit, int windowSeconds, boolean failClosed) {
    String redisKey = KEY_PREFIX + key;

    try {
      Long count =
          stringRedisTemplate.execute(
              RATE_LIMIT_SCRIPT, List.of(redisKey), String.valueOf(windowSeconds));

      if (count == null)
        throw new com.example.RideConnect.api.exception.LimiterUnavailableException();
      long current = count;

      if (current > limit) {
        log.warn("Authentication request throttled");
        return false;
      }

      return true;

    } catch (org.springframework.dao.DataAccessException ex) {
      log.error("Rate limit storage unavailable");
      if (failClosed) throw new com.example.RideConnect.api.exception.LimiterUnavailableException();
      return !failClosed;
    }
  }

  public long getRetryAfterSeconds(String key) {
    try {
      Long ttl = stringRedisTemplate.getExpire(KEY_PREFIX + key);
      return ttl == null ? -1 : Math.max(0, ttl);
    } catch (org.springframework.dao.DataAccessException ex) {
      return -1;
    }
  }
}
