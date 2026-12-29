# Infrastructure Module Documentation

## Overview

This module contains implementation details for persistence, caching, Redis integration, and asynchronous background processing.

## Main components

- `JpaUserRepository`, `JpaRefreshTokenRepository`, `JpaPasswordResetTokenRepository`: repository adapters
- `MailOutbox`: transactional mail jobs
- `EmailQueueWorker`: scheduled worker for processing email jobs
- `RateLimiterService`: Redis-based distributed rate limiting
- `RedisConfig`: configures RedisTemplate and StringRedisTemplate
- `CacheConfig`: configures Spring Cache to use Redis caches
- `AsyncConfig`: configures async email thread pool
- `SchedulingConfig`: enables scheduled jobs and thread pool

## Persistence

The application uses Spring Data JPA for domain persistence.

### Repositories

- `JpaUserRepository` implements `UserRepository`
- `JpaRefreshTokenRepository` implements `RefreshTokenRepository`
- `JpaPasswordResetTokenRepository` implements `PasswordResetTokenRepository`

These adapters keep Spring Data interfaces package-private and expose only application-layer ports.

## Redis

### Redis cache

`CacheConfig` defines a Redis-backed cache manager for [public summaries](users.md). Owner and admin reads bypass the cache. V2 stores administrator grants separately from user roles. Browser sessions and approval checks read PostgreSQL.

- Cache name: `public-users-v1`
- TTL configured by `app.cache.users-ttl-seconds`
- Keys serialized as strings
- Values serialized as JSON with a type-safe serializer

See [rate limits](AUTH.md#authentication-throttling) and [mail recovery](EMAIL.md). The scheduled worker uses PostgreSQL. Redis loss affects rate budgets and cache entries.
