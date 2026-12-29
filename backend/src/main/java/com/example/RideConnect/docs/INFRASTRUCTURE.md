# Infrastructure Module Documentation

## Overview

This module contains implementation details for persistence, caching, Redis integration, and asynchronous background processing.

## Main components

- `JpaUserRepository`, `JpaRefreshTokenRepository`, `JpaPasswordResetTokenRepository`: repository adapters
- `RedisEmailQueue`: Redis-backed email queue implementation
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

### Redis queue

`RedisEmailQueue` stores email jobs in Redis lists.

- Queue key: `app.email-queue.queue-key`
- Dead letter key: `app.email-queue.dead-letter-key`

### Rate limiting

`RateLimiterService` uses a Redis Lua script to atomically increment request counters and set expiry.

Supported scopes:

- `IP`
- `EMAIL`
- `USER_ID`

The `RateLimitInterceptor` applies the `@RateLimit` annotation at controller methods.

## Asynchronous processing

`AsyncConfig` enables `@Async` and defines an `emailTaskExecutor`:

- core pool size: 2
- max pool size: 5
- queue capacity: 100

This executor is used to send emails without blocking request threads.

## Scheduled jobs

`SchedulingConfig` enables scheduling with a thread pool of 2 threads.

`TokenCleanupService` runs cleanup jobs to delete old refresh tokens and password reset tokens older than `app.cleanup.retention-days`.

## Email job model

`EmailJob` is the queued payload for email sending.

- `type`: `VERIFICATION` or `PASSWORD_RESET`
- `to`: recipient email
- `name`: recipient display name
- `token`: verification or reset token
- `userId`: user UUID for verification jobs
- `retryCount`: retry attempts
- `createdAt`: enqueue timestamp

The worker retries failed jobs until `app.email-queue.max-retries` is exceeded, then dead-letters them.
