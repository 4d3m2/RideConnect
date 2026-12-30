package com.example.RideConnect.common.ratelimit;

import com.example.RideConnect.common.annotation.RateLimit;
import com.example.RideConnect.infrastructure.redis.RateLimiterService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

  private final RateLimiterService rateLimiterService;
  private final ClientAddress clientAddress;

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {

    if (!(handler instanceof HandlerMethod handlerMethod)) return true;

    RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
    if (rateLimit == null) return true;

    rateLimiterService.check(
        handlerMethod.getMethod().getName(),
        clientAddress.resolve(request),
        rateLimit.limit(),
        rateLimit.windowSeconds());
    return true;
  }
}
