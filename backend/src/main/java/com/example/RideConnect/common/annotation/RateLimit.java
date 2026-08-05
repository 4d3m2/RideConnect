package com.example.RideConnect.common.annotation;

import com.example.RideConnect.common.ratelimit.RateLimitScope;
import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {
  RateLimitScope scope() default RateLimitScope.IP;

  int limit() default 10;

  int windowSeconds() default 60;

  boolean failClosed() default false;

  String message() default "Too many requests. Please try again later.";
}
