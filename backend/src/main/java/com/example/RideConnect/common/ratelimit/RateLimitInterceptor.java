package com.example.RideConnect.common.ratelimit;

import com.example.RideConnect.api.exception.TooManyRequestsException;
import com.example.RideConnect.common.annotation.RateLimit;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.infrastructure.redis.RateLimiterService;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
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

    String identifier = resolveIdentifier(request, rateLimit.scope());
    String rateLimitKey = buildKey(handlerMethod, identifier);

    boolean allowed =
        rateLimiterService.isAllowed(
            rateLimitKey, rateLimit.limit(), rateLimit.windowSeconds(), rateLimit.failClosed());

    if (!allowed) {
      long retryAfter = rateLimiterService.getRetryAfterSeconds(rateLimitKey);
      throw new TooManyRequestsException(rateLimit.message(), retryAfter);
    }

    return true;
  }

  private String resolveIdentifier(HttpServletRequest request, RateLimitScope scope) {
    return switch (scope) {
      case IP -> clientAddress.resolve(request);
      case EMAIL -> extractEmail(request);
      case USER_ID -> extractUserId();
    };
  }

  private String buildKey(HandlerMethod handler, String identifier) {
    return handler.getBeanType().getSimpleName()
        + ":"
        + handler.getMethod().getName()
        + ":"
        + identifier;
  }

  private String extractEmail(HttpServletRequest request) {
    String email = request.getParameter("email");
    if (email != null && !email.isBlank()) return email;
    throw new IllegalStateException(ErrorMessages.RATE_LIMIT.EMAIL_REQUIRED());
  }

  private String extractUserId() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated()) {
      throw new IllegalStateException(ErrorMessages.RATE_LIMIT.AUTHENTICATED_REQUEST());
    }
    if (auth.getPrincipal() instanceof AuthenticatedUser principal) {
      return principal.getUserId().toString();
    }
    throw new IllegalStateException(ErrorMessages.RATE_LIMIT.AUTHENTICATED_USER());
  }
}
