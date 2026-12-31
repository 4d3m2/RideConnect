# Security Module Documentation

## Overview

This module implements authentication and authorization for RideConnect, including:

- JWT-based access and refresh tokens
- Cookie-based token transport for browser clients
- OAuth2 social login (Google)
- Spring Security configuration and custom authentication handling
- UserDetails integration for Spring Security
- Role-based authorization and method-level security

## Main components

- `SecurityConfig`: HTTP security rules and OAuth2 login setup
- `JwtAuthFilter`: verifies access tokens on protected requests
- `JwtService`: generates and validates access and refresh JWTs
- `CookieService`: manages httpOnly access/refresh token cookies
- `UserDetailsServiceImpl`: loads domain users for Spring Security
- `OAuth2UserService`: finds or creates OAuth2-backed users
- `AuthenticatedUser`: principal used for authenticated requests

## HTTP security rules

The security filter chain allows public access to:

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/verify-email`
- `POST /api/v1/auth/request-reset`
- `POST /api/v1/auth/reset-password`
- `/oauth2/**`
- `/login/oauth2/**`


POST /api/v1/users is denied to everyone. All other account requests require authentication. See the [account contract](users.md).

The security context is request-scoped. JwtAuthFilter verifies the access cookie or bearer token and checks the current session and active account in PostgreSQL. A revoked session or inactive account gets 401.

## JWT design

### Access tokens

- Signed with `app.jwt.access-secret`
- Short-lived: `app.jwt.access-token-ttl`
- Payload contains:
  - `sub` = userId
  - `tokenId`
- Issued-at and expiry timestamps bound the lifetime. The server loads permissions and profile state from PostgreSQL.

### Refresh tokens

- Signed with `app.jwt.refresh-secret`
- Long-lived: `app.jwt.refresh-token-ttl`
- Minimal payload:
  - `sub` = userId
  - `tokenId`
- Stored in the database as a SHA-256 hash only
- Rotated on each refresh request

### Token hashing

`JwtService.hashToken(rawToken)` returns a lowercase SHA-256 hex string.

Raw refresh tokens are never persisted in the database.

## Cookie strategy

The application stores JWTs in httpOnly cookies for browser clients.

### Access token cookie

- name: `accessToken`
- path: `/`
- maxAge: matches access token TTL
- httpOnly: true
- sameSite: Strict
- secure: controlled by `app.cookie.secure`

### Refresh token cookie

- name: `refreshToken`
- path: `/api/v1/auth/refresh`
- maxAge: matches refresh token TTL
- httpOnly: true
- sameSite: Strict
- secure: controlled by `app.cookie.secure`

Refresh tokens are only sent to the refresh endpoint by the browser because of the restricted cookie path.

## OAuth2 flow

The application supports OAuth2 social login via Google when configured.

### Provider handling

- `OAuth2UserService` delegates provider user info retrieval to Spring Security
- It resolves provider-specific attributes and normalizes them into `OAuth2UserInfo`
- It first looks up users by `authProvider` and `providerId`
- If the email already exists for a local account, it rejects the login to avoid unsafe auto-linking
- New OAuth2 users are created as:
  - `status = ACTIVE`
  - `verified = true`
  - `authProvider = GOOGLE`
  - `password = null`
  - default role: `ROLE_PASSENGER`
  - synthetic placeholder `cin`

### Success / failure handlers

- `OAuth2SuccessHandler` handles post-login behavior
- `OAuth2FailureHandler` handles OAuth2 failures and redirects with errors

## Authorization

Method-level authorization is enabled with `@EnableMethodSecurity`.

- `@PreAuthorize("isAuthenticated()")` protects authenticated-only endpoints
- `UserSecurity.isAdmin(authentication)` requires a current V5 grant, live local session and matching TLS client certificate on each privileged request. A legacy role entry never qualifies. Only the [server operator procedure](../../../../../../../../LOCAL_DEVELOPMENT.md#administrator-access) changes grants.
- Owner-sensitive endpoints use `UserSecurity.isOwner(authentication, #id)`

## Authentication provider

A `DaoAuthenticationProvider` is wired with `UserDetailsServiceImpl` and a versioned password encoder with legacy bcrypt fallback.

`UserDetailsServiceImpl` loads a domain `User` by email and exposes Spring Security state flags:

- `isEnabled()` returns true only for active, verified users
- `isAccountNonLocked()` returns false for suspended or deleted users

This enforces account status checks during password authentication.
