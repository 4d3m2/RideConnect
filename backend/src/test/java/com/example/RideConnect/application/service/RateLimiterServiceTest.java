package com.example.RideConnect.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.infrastructure.redis.RateLimiterService;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

@ExtendWith(MockitoExtension.class)
@DisplayName("RateLimiterService")
class RateLimiterServiceTest {

  @Mock private StringRedisTemplate stringRedisTemplate;
  @InjectMocks private RateLimiterService rateLimiterService;

  private static final String KEY = "AuthController:login:192.168.1.1";
  private static final int LIMIT = 5;
  private static final int WINDOW = 300;

  @Nested
  @DisplayName("isAllowed()")
  class IsAllowedTests {

    @Test
    @DisplayName("allows when under the limit")
    void allowsWhenUnderLimit() {
      when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), any())).thenReturn(3L);

      assertThat(rateLimiterService.isAllowed(KEY, LIMIT, WINDOW, false)).isTrue();
    }

    @Test
    @DisplayName("allows at exactly the limit")
    void allowsAtExactLimit() {
      when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), any())).thenReturn(5L);

      assertThat(rateLimiterService.isAllowed(KEY, LIMIT, WINDOW, false)).isTrue();
    }

    @Test
    @DisplayName("denies when over the limit")
    void deniesWhenOverLimit() {
      when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), any())).thenReturn(6L);

      assertThat(rateLimiterService.isAllowed(KEY, LIMIT, WINDOW, false)).isFalse();
    }

    @Test
    @DisplayName("fails open when Redis unavailable and failClosed=false")
    void failsOpenWhenRedisUnavailableAndNotFailClosed() {
      when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), any()))
          .thenThrow(new RedisConnectionFailureException("Connection refused"));

      assertThat(rateLimiterService.isAllowed(KEY, LIMIT, WINDOW, false)).isTrue();
    }

    @Test
    @DisplayName("fails closed when Redis unavailable and failClosed=true")
    void failsClosedWhenRedisUnavailableAndFailClosed() {
      when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), any()))
          .thenThrow(new RedisConnectionFailureException("Connection refused"));

      assertThatThrownBy(() -> rateLimiterService.isAllowed(KEY, LIMIT, WINDOW, true))
          .isInstanceOf(com.example.RideConnect.api.exception.LimiterUnavailableException.class);
    }

    @Test
    @DisplayName("different keys are independent")
    void differentKeysAreIndependent() {
      String blockedKey = "AuthController:login:10.0.0.1";
      String allowedKey = "AuthController:login:10.0.0.2";

      when(stringRedisTemplate.execute(
              any(RedisScript.class), eq(List.of("rideconnect:rate:" + blockedKey)), any()))
          .thenReturn(6L);

      when(stringRedisTemplate.execute(
              any(RedisScript.class), eq(List.of("rideconnect:rate:" + allowedKey)), any()))
          .thenReturn(2L);

      assertThat(rateLimiterService.isAllowed(blockedKey, LIMIT, WINDOW, false)).isFalse();
      assertThat(rateLimiterService.isAllowed(allowedKey, LIMIT, WINDOW, false)).isTrue();
    }
  }
}
