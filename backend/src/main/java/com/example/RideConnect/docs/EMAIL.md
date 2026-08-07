# Email Service Documentation

## Overview

RideConnect sends transactional emails for account verification and password reset.

The flow is simple:

1. Auth actions trigger an email send
2. The backend builds a frontend link with a token
3. A Thymeleaf HTML template is rendered
4. The message is sent through SMTP asynchronously

## Main components

- `EmailService`: sends verification and password reset emails
- `EmailTemplateService`: renders the HTML email content
- `EmailProperties`: holds email-related configuration
- `EmailConfig`: configures the Thymeleaf email template engine
- `AsyncConfig`: runs email sending in the background

## How it works

- `AuthService.register(...)` sends a verification email
- `AuthService.requestPasswordReset(...)` sends a password reset email
- The email includes a link to the frontend page using the token as a query parameter
- The HTML body is rendered from templates in `src/main/resources/templates/email/`

## Configuration

Email settings come from:

- `spring.mail.*` for SMTP connection details
- `app.email.*` for sender info and frontend URLs

## Email Queue

The application uses a Redis-backed email queue to decouple email generation from SMTP delivery.

- `EmailQueuePort` defines the queue contract.
- `RedisEmailQueue` serializes `EmailJob` objects to JSON and pushes them into a Redis list.
- `EmailQueueWorker` polls the queue on a schedule and dispatches jobs to `EmailService`.
- Failed jobs are retried up to `app.email-queue.max-retries`, and then moved to a dead letter queue.
- Queue keys are configured by `app.email-queue.queue-key` and `app.email-queue.dead-letter-key`.

The queue worker is enabled by `app.email-queue.worker.enabled` and polls at `app.email-queue.poll-interval-ms`.

## Notes

- Email sending is asynchronous, so it does not block API requests
- Failures are logged but do not fail the request flow
- The current implementation supports verification and password reset emails only
