# Auth Module Documentation

## Overview

The auth module in `RideConnect` handles both local credential authentication and OAuth2 social login. It implements:

- User registration with email verification
- Email/password login
- JWT access + refresh token issuance and rotation
- Logout and session revocation
- Password reset flow
- OAuth2 login via external providers
- Security guards for enumeration resistance, token reuse detection, and provider separation

The main auth classes live in:

- `com.example.RideConnect.api.controller.AuthController`
- `com.example.RideConnect.application.service.AuthService`
- `com.example.RideConnect.infrastructure.security.SecurityConfig`
- `com.example.RideConnect.infrastructure.security.jwt.*`
- `com.example.RideConnect.infrastructure.security.oauth2.*`
- `com.example.RideConnect.infrastructure.email.EmailService`

## API Endpoints

All auth endpoints are rooted at `POST /api/v1/auth`.

| Endpoint | Purpose | Auth required | Notes |
|---|---|---|---|
| `/register` | Register a new local user | No | Creates PENDING user and sends verification email |
| `/verify-email` | Verify email & activate account | No | Accepts JSON `{"token":"…"}` |
| `/login` | Authenticate with email/password | No | Issues access + refresh tokens via secure httpOnly cookies, returns user info only |
| `/refresh` | Rotate refresh token | No | Issues new token pair via secure httpOnly cookies and revokes old refresh token |
| `/logout` | Log out current session | Yes | Uses access token claims to revoke refresh token and clears cookies |
| `/change-password` | Change password for authenticated local user | Yes | Requires current password and clears cookies on success |
| `/request-reset` | Request password reset email | No | Sends reset email if user exists (silent on OAuth2) |
| `/reset-password` | Reset password using token | No | Uses reset token plus new password and clears token cookies |

## Local Authentication Flow

### Registration

`AuthService.register(RegisterRequestDto)` performs:

1. Encode the password
2. Return the same 200 response without creating a user or scheduling mail on duplicate email or CIN
3. Build `User` domain entity with:
   - `authProvider = LOCAL` with passenger access only
   - `status = PENDING`
   - `verified = false`
4. Domain validation for required fields and role-specific rules
5. Persist the user
6. Generate an email verification token
7. Hash the token and store it on the user
8. Enqueue verification mail for the worker

Registration returns a generic message. New registration, reset and change passwords require 15–128 Unicode code points, excluding blank values, single-character repetitions and the service names `RideConnect` and `Ride Connect` in any case. No character classes are required. Login retains compatibility with existing credentials. Use a unique passphrase. The UI and API must ship together.

### Email Verification

`AuthService.verifyEmail(String rawToken)`:

1. Hashes the incoming token using `JwtService.hashToken`
2. Looks up the user by `verificationTokenHash`
3. Validates expiry and hash match
4. Activates the account by setting `verified=true` and `status=ACTIVE`
5. Clears verification token fields

This flow prevents leaking verification state and does not reveal whether the token was expired or invalid.

### Login

`AuthService.login(LoginRequestDto)` performs:

1. Loads user by email using `UserRepository.findByEmailForAuth`
2. Exclude OAuth accounts from credential authentication
3. Spend a password encoding operation on missing and OAuth accounts and return the same 401 as for wrong credentials
4. Verifies the password with `PasswordEncoder`
5. Checks that the user is `ACTIVE` and `verified`
6. Issues an access token and refresh token pair

### Token Issuance

`JwtService` generates:

- Access token:
  - `sub` = userId
  - `tokenId`
  - `iat`, `exp`
- Refresh token:
  - `sub` = userId
  - `tokenId`
  - `iat`, `exp`

The token pair uses separate signing secrets for access and refresh tokens.

### Refresh

`AuthService.refresh(String)` implements refresh token rotation and reuse detection:

1. Verify refresh token signature and expiry with `JwtService.verifyRefreshToken`
2. Find the stored refresh token row including revoked tokens
3. Reject missing tokens. A revoked token triggers an attempt to revoke all sessions.
4. Compare the stored hash with `JwtService.hashToken(rawRefreshToken)`
5. If the hash does not match, revoke all sessions
6. Revoke the old refresh token row
7. Issue a new access token and refresh token
8. Persist the successor with the original database expiry. Require sign-in at that deadline even if a newer JWT or cookie has time left.

This provides defense in depth: holder-of-token proof plus server-side state and reuse detection.

### Logout

`AuthController.logout` uses `AuthenticatedUser` claims extracted from the access token to revoke the device family identified by `tokenId`.

### Change Password

`AuthController.changePassword` is protected and requires a valid access token. It uses the authenticated principal's `userId` and `tokenId`, preventing IDOR.

`ChangePasswordRequestDto` demands:

- `currentPassword`
- `newPassword` following the registration policy

This follows the best practice of requiring the current password for sensitive account changes.

## Password Reset Flow

### Request Reset

`/request-reset` accepts JSON `{"email":"user@example.invalid"}`. `AuthService.requestPasswordReset`:

- Looks up the user by email
- Skip inactive, provider and currently granted administrator accounts silently. Redemption checks these conditions again. Revoke before administrator recovery.
- Otherwise, generates a reset token, hashes it, stores it in `PasswordResetToken`
- Sends a password reset email asynchronously via `EmailService`

The response is intentionally identical for known and unknown emails to prevent account enumeration.

### Reset Password

`AuthService.resetPassword(ResetPasswordRequestDto)`:

- Hashes the incoming reset token
- Finds the `PasswordResetToken` row including used tokens
- Validates token state and expiry
- Marks the token as used
- Revokes all refresh tokens for that user
- Updates the user's password

This design protects against reused reset tokens and forces session invalidation after password reset.

## JWT Security Design

### Access Token

- Short-lived: `app.jwt.access-token-ttl` (default 900000 ms / 15 min)
- Signed with `app.jwt.access-secret`
- Contains the account subject, tokenId, issued-at and expiry timestamps
- Verified on each request by `JwtAuthFilter`
- Identifies the account and live session loaded from PostgreSQL

### Refresh Token

- Long-lived: `app.jwt.refresh-token-ttl` (default 604800000 ms / 7 days)
- Signed with `app.jwt.refresh-secret`
- Minimal payload: only `userId` and `tokenId`
- Stored in DB as SHA-256 hash in `RefreshToken.tokenHash`
- Rotated on each refresh request
- Logout revokes the current session. Replay and hash mismatch commit account-wide revocation even on HTTP 401. Concurrent refresh has one winner and replay invalidates that winner too.

### Token Hashing

- `JwtService.hashToken(rawToken)` returns a lowercase SHA-256 hex string
- Raw refresh/reset tokens are never persisted in the database
- Hashing protects token state from DB exposure

### JwtAuthFilter

`JwtAuthFilter` is a `OncePerRequestFilter` that:

- Extracts `Authorization: Bearer ...`
- Validates the access token signature and expiry
- Returns a consistent JSON 401 response when invalid
- Builds `AuthenticatedUser` from the live account and verified session ID
- Skips auth endpoints and OAuth2 flows
- Allows public endpoints to operate anonymously

The filter intentionally writes 401 responses itself because it runs outside MVC exception handling.

## Spring Security Configuration

`SecurityConfig` defines:

- Stateless sessions via `SessionCreationPolicy.STATELESS`
- Public auth endpoints:
  - `/api/v1/auth/register`
  - `/api/v1/auth/login`
  - `/api/v1/auth/refresh`
  - `/api/v1/auth/verify-email`
  - `/api/v1/auth/request-reset`
  - `/api/v1/auth/reset-password`
- OAuth2 authorization endpoints as public:
  - `/oauth2/**`
  - `/login/oauth2/**`
- `JwtAuthFilter` inserted before `UsernamePasswordAuthenticationFilter`
- A `DaoAuthenticationProvider` wired to `UserDetailsServiceImpl`
- Spring PBKDF2 for new passwords and bcrypt verification for legacy hashes
- Custom JSON error bodies for unauthenticated and forbidden responses

## OAuth2 Flow

The app supports social login through Spring Security OAuth2.

### Provider Mapping

`OAuth2UserService` resolves providers by the registration ID:

- `google` → `AuthProvider.GOOGLE`

Provider-specific attribute normalization is handled by `OAuth2UserInfo`.

### User Loading

On OAuth2 callback:

1. Spring exchanges the authorization code and loads Google user info. Require a nonblank subject and email with email_verified set to true
2. `OAuth2UserService.loadUser()` normalizes the attributes
3. It attempts to find an existing user by `(authProvider, providerId)` first
4. If found, it updates profile data such as photo
5. If not found, it checks for email conflicts with existing LOCAL accounts
6. If no conflict, it creates a new `User` with:
   - `status = ACTIVE`
   - `verified = true`
   - `password = null`
   - default `roles = [ROLE_PASSENGER]`
   - synthetic `cin` placeholder `OAUTH2-<providerId>`

### Success Handling

`OAuth2SuccessHandler`:

- Issues an access token + refresh token
- Persists the refresh token row
- Redirects the browser to `app.oauth2.redirect-uri`
- Sets HttpOnly cookies and signals success via `oauth2=success`. The frontend requests the owner view from `/api/v1/users/me`.

### Failure Handling

`OAuth2FailureHandler` returns only an allowlisted error code to the frontend callback. The client ignores arbitrary detail text.

## Domain Model Notes

### `User`

Important auth fields:

- `authProvider`: `LOCAL`, `GOOGLE`, `GITHUB`
- `providerId`: external provider ID for OAuth2 users
- `verified`: whether the user completed email verification
- `status`: `ACTIVE`, `PENDING`, `SUSPENDED`, `DELETED`
- Internal roles track passenger and driver access. Administration also requires a current operator grant and the matching client certificate.
- `verificationTokenHash`, `verificationTokenExpiry`: used for email verification
- `password`: nullable for OAuth2 accounts

Domain guards enforce:

- LOCAL accounts must have a password
- OAuth2 accounts must have a providerId
- OAuth2 users cannot authenticate with credentials
- PENDING users cannot log in until verified

### `RefreshToken`

Represents one active session. Key properties:

- `tokenHash`
- `tokenId`
- `revoked`
- `expiresAt`
- `revokedAt`

### `PasswordResetToken`

Represents one reset request. Key properties:

- `tokenHash`
- `used`
- `expiresAt`
- `usedAt`

## DTO Contracts

### RegisterRequestDto

Required fields:
- `name`, `lastname`
- `birthDate`
- `sex`
- `cin`
- `email`
- `phone`
- `password`

Only address and photo are optional. Clients cannot supply role, license, salary or verification fields. See [account permissions and response fields](users.md).

### LoginRequestDto

- `email`
- `password`

### Refresh

The refresh cookie supplies the token. Login and refresh return the [owner view](users.md).

### ChangePasswordRequestDto

- `currentPassword`
- `newPassword`

### ResetPasswordRequestDto

- `token`
- `newPassword`

## Configuration

### JWT Properties

Configured in `application.yml` under `app.jwt`:

- `access-secret`: environment variable `JWT_ACCESS_SECRET`
- `refresh-secret`: environment variable `JWT_REFRESH_SECRET`
- `access-token-ttl`: default 900000 ms (15 min)
- `refresh-token-ttl`: default 604800000 ms (7 days)

### OAuth2 Redirect URI

Configured under `app.oauth2.redirect-uri`.

### OAuth2 Provider Configuration

Google OAuth2 settings are loaded from environment variables:

- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`

## Email Sending

See [mail delivery](EMAIL.md) for outbox claims, retries, expiration and recovery.

## Security Principles and Design Choices

- Use short-lived access tokens and separate long-lived refresh tokens
- Sign access and refresh tokens with different secrets
- Hash refresh/reset tokens before storing in DB
- Keep revoked tokens for reuse detection instead of deleting them immediately
- Enforce email verification before login for LOCAL users
- Protect against user enumeration and timing attacks
- Handle OAuth2 email conflicts explicitly rather than auto-linking accounts
- Use current permissions from PostgreSQL. Ignore any historical role claim.
- Use `UserDetailsServiceImpl` only for credential authentication, not for JWT bearer requests

## Important Notes

- `JwtAuthFilter.shouldNotFilter()` excludes auth endpoints and OAuth2 flow paths from JWT validation
- `SecurityConfig` enables `@EnableMethodSecurity`, so `@PreAuthorize` annotations work
- Password-reset and email verification tokens are server-side stateful and expire independently of their JWT-like raw values
- OAuth2 users are created as `ACTIVE` and `verified=true`, while LOCAL users must verify email first

## References

- `AuthController` for endpoint contracts
- `AuthService` for auth business rules
- `JwtService` for token generation/verification/hash logic
- `SecurityConfig` for HTTP security rules and filter ordering
- `JwtAuthFilter` for per-request bearer token validation
- `OAuth2UserService`, `OAuth2SuccessHandler`, `OAuth2FailureHandler` for social login behavior
- `UserDetailsServiceImpl` and `AuthenticatedUser` for Spring Security integration
- `RefreshToken` and `PasswordResetToken` for session and reset lifecycle management

## Browser writes and proxies

Every unsafe request, including public authentication forms, requires the exact `Origin` configured by `FRONTEND_URL` and `X-RideConnect: 1`. A missing or duplicate value or an unapproved origin returns 403 before controller work. This header is public. Protection depends on the browser enforcing preflight and credentialed CORS for one origin. Use the shared HTTP client. CLI callers must set both headers. Google callback GET uses OAuth state. Use same-site frontend and API hosts for Strict cookies.

Production defaults to Secure host-only HttpOnly cookies, access on `/` for 900 seconds and refresh on `/api/v1/auth/refresh` for 604800 seconds. The local launcher disables Secure for loopback HTTP. Clearing uses matching paths and zero Max-Age. Rejected refresh also clears both cookies.

Forwarded scheme and host are ignored. Only set `APP_TRUSTED_PROXY` to an exact directly connected ingress IP if that ingress replaces X-Forwarded-For with one literal IP. Chains, duplicates and malformed values fall back to the peer. Block direct traffic to the backend in this topology.

## Authentication throttling

Each endpoint counts requests per [client IP](#browser-writes-and-proxies) in a fixed Redis window from the first attempt, including malformed forms that pass the browser filter. Password login allows 5 per 300 seconds, registration 12 per hour, reset requests 10 per hour, verification and reset submissions each 10 per 300 seconds. Login additionally allows 10 attempts per normalized email per 300 seconds. Password change allows 5 per account per 300 seconds. Reset requests also allow 3 per trimmed lowercase email per hour. The address now travels in a JSON body. Digesting identifiers keeps literal addresses out of keys and logs. These digests are still guessable, so restrict Redis access.

An excess returns 429 and Retry-After in seconds. Counter failures return 503 with a five-second retry suggestion before authentication changes. Redis command timeout is two seconds. Restore the service and its scripting permissions, then retry. Lost keys restart budgets. Existing session refresh and logout use PostgreSQL independently. Shared networks can share a budget and distributed clients can evade per-IP limits. Review ingress controls before release.
