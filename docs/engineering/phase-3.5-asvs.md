# Phase 3.5 · ASVS review · 2026-12-31

[Review scope, revision and risks](phase-3.5.md) · [OWASP ASVS 5.0.0 source CSV](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/docs_en/OWASP_Application_Security_Verification_Standard_5.0.0_en.csv)

Each row maps one requirement through Level 2 to the local candidate. Read the source for the normative wording. Evidence means a specific code review or test supports the stated scope. It does not certify full compliance. Unverified means incomplete evidence, Gap identifies a known shortfall against the production target, Deployment requires environment evidence, and N/A describes an absent feature. Follow-ups belong to the maintainer before production unless the release record sets an earlier deadline.

45 Unverified · 94 Evidence · 76 N/A · 5 Gap · 33 Deployment

## V1

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-1.1.1 | 2 | Unverified | Spring binding and fragment parsing inspected. Verify canonicalization across intermediaries. |
| v5.0.0-1.1.2 | 2 | Evidence | React text children and Thymeleaf th:text. BrowserJourney shows markup as text. |
| v5.0.0-1.2.1 | 1 | Evidence | React text children and Thymeleaf th:text. BrowserJourney shows markup as text. |
| v5.0.0-1.2.2 | 1 | Evidence | safeAvatar, fixed destinations, UriComponentsBuilder and hex mail fragments. auth.test.tsx covers unsafe URLs. |
| v5.0.0-1.2.3 | 1 | N/A | No application code constructs JavaScript from request data. |
| v5.0.0-1.2.4 | 1 | Evidence | JdbcDirectoryStore binds page values and switches on order. Repository parameters and outbox JDBC binds reviewed. InfrastructureIT. |
| v5.0.0-1.2.5 | 1 | Evidence | ArchitectureTest checks compiled application dependencies. Test launchers use fixed commands. |
| v5.0.0-1.2.6 | 2 | N/A | No LDAP, XPath or TeX processing. |
| v5.0.0-1.2.7 | 2 | N/A | No LDAP, XPath or TeX processing. |
| v5.0.0-1.2.8 | 2 | N/A | No LDAP, XPath or TeX processing. |
| v5.0.0-1.2.9 | 2 | N/A | No request-built regular expressions. |
| v5.0.0-1.3.1 | 1 | N/A | No rich text, SVG ingestion or user-defined expressions. |
| v5.0.0-1.3.2 | 1 | Evidence | No dynamic code evaluation in the account flows. BrowserJourney checks production CSP. |
| v5.0.0-1.3.3 | 2 | Unverified | Review each new rendering context. Unused chart CSS injection helper must stay developer-controlled. |
| v5.0.0-1.3.4 | 2 | N/A | No rich text, SVG ingestion or user-defined expressions. |
| v5.0.0-1.3.5 | 2 | N/A | No rich text, SVG ingestion or user-defined expressions. |
| v5.0.0-1.3.6 | 2 | Evidence | Provider and mail hosts come from configuration. Avatar URLs are browser-only. No arbitrary URL fetch endpoint. |
| v5.0.0-1.3.7 | 2 | Evidence | EmailTemplateService uses fixed templates, escaped variables and fixed fragments. |
| v5.0.0-1.3.8 | 2 | N/A | No request-driven JNDI or memcache protocol. |
| v5.0.0-1.3.9 | 2 | N/A | No request-driven JNDI or memcache protocol. |
| v5.0.0-1.3.10 | 2 | Evidence | Constant format strings in directory SQL and application logging. |
| v5.0.0-1.3.11 | 2 | Unverified | EmailService uses address APIs, fixed subjects and escaped names. Verify address handling through the selected relay. |
| v5.0.0-1.4.1 | 2 | N/A | No application native buffer manipulation. Native dependencies covered separately. |
| v5.0.0-1.4.2 | 2 | Evidence | DirectoryQuery bounds inputs and JdbcDirectoryStore widens before multiplication. DirectoryTest. |
| v5.0.0-1.4.3 | 2 | Unverified | Managed runtimes, JDBC and mail clients. Verify pool recovery under sustained load. |
| v5.0.0-1.5.1 | 1 | N/A | No XML input contract. Revisit if an XML converter is enabled. |
| v5.0.0-1.5.2 | 2 | Evidence | Explicit request records, AccountWrite and typed Redis serialization in CacheConfig. |

## V2

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-2.1.1 | 1 | Unverified | AUTH.md and users.md cover credentials and profile fields. Complete all field lengths and cross-field rules. |
| v5.0.0-2.1.2 | 2 | Unverified | AUTH.md and users.md cover credentials and profile fields. Complete all field lengths and cross-field rules. |
| v5.0.0-2.1.3 | 2 | Evidence | AUTH.md throttling and users.md directory bounds exercised in RateLimitIT and InfrastructureIT. |
| v5.0.0-2.2.1 | 1 | Unverified | DTO constraints and User guards. Establish identity and license validation requirements before relying on those values. |
| v5.0.0-2.2.2 | 1 | Evidence | Controller validation, domain guards and SQL constraints. InfrastructureIT rejects extra fields. |
| v5.0.0-2.2.3 | 2 | Unverified | DTO constraints and User guards. Establish identity and license validation requirements before relying on those values. |
| v5.0.0-2.3.1 | 1 | Evidence | SessionIT verifies competing issuance, reset and grant ordering. MailOutboxIT checks commit isolation and leases. |
| v5.0.0-2.3.2 | 2 | Evidence | AUTH.md throttling and users.md directory bounds exercised in RateLimitIT and InfrastructureIT. |
| v5.0.0-2.3.3 | 2 | Evidence | SessionIT verifies competing issuance, reset and grant ordering. MailOutboxIT checks commit isolation and leases. |
| v5.0.0-2.3.4 | 2 | Evidence | SessionIT verifies competing issuance, reset and grant ordering. MailOutboxIT checks commit isolation and leases. |
| v5.0.0-2.4.1 | 2 | Unverified | RateLimitIT verifies authentication budgets. Measure aggregate load and set global limits including OAuth and directory traffic. |

## V3

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-3.2.1 | 1 | Unverified | JSON responses and nosniff observed. Check every document and non-document route through the edge. |
| v5.0.0-3.2.2 | 1 | Evidence | React text children and Thymeleaf th:text. BrowserJourney shows markup as text. |
| v5.0.0-3.3.1 | 1 | Evidence | SecureBrowserIT verifies Secure, Strict and HttpOnly on app cookies. Provider state cookie needs separate deployment review. |
| v5.0.0-3.3.2 | 2 | Evidence | SecureBrowserIT verifies Secure, Strict and HttpOnly on app cookies. Provider state cookie needs separate deployment review. |
| v5.0.0-3.3.3 | 2 | Gap | Unprefixed session names. Plan a coordinated cookie migration including refresh path and legacy clearing. |
| v5.0.0-3.3.4 | 2 | Evidence | SecureBrowserIT verifies Secure, Strict and HttpOnly on app cookies. Provider state cookie needs separate deployment review. |
| v5.0.0-3.4.1 | 1 | Deployment | Verify HSTS and nosniff on all edge responses including errors and static files. BrowserJourney checks login nosniff. |
| v5.0.0-3.4.2 | 1 | Evidence | BrowserIT and SecureBrowserIT check single-origin credentialed preflight and denied mutations without proof. |
| v5.0.0-3.4.3 | 2 | Unverified | proxy.ts uses per-response nonces and strict-dynamic. BrowserJourney checks changes. Tighten inline styles and check all edge routes. |
| v5.0.0-3.4.4 | 2 | Deployment | Verify HSTS and nosniff on all edge responses including errors and static files. BrowserJourney checks login nosniff. |
| v5.0.0-3.4.5 | 2 | Evidence | proxy.ts sets no-referrer and frame-ancestors none. BrowserJourney checks account page headers. |
| v5.0.0-3.4.6 | 2 | Evidence | proxy.ts sets no-referrer and frame-ancestors none. BrowserJourney checks account page headers. |
| v5.0.0-3.5.1 | 1 | N/A | Browser writes depend on preflight. See 3.5.2. |
| v5.0.0-3.5.2 | 1 | Evidence | BrowserIT and SecureBrowserIT check single-origin credentialed preflight and denied mutations without proof. |
| v5.0.0-3.5.3 | 1 | Evidence | Mutation routes require POST, PUT or DELETE. OAuth callback GET returns through Spring state handling. |
| v5.0.0-3.5.4 | 2 | Deployment | Confirm dedicated, same-site frontend and API hostnames and isolation from unrelated sites. |
| v5.0.0-3.5.5 | 2 | N/A | No postMessage consumer. |
| v5.0.0-3.7.1 | 2 | Evidence | Next and React web platform, fixed client navigation and configured OAuth endpoints. auth.test.tsx and GoogleLoginIT. |
| v5.0.0-3.7.2 | 2 | Evidence | Next and React web platform, fixed client navigation and configured OAuth endpoints. auth.test.tsx and GoogleLoginIT. |

## V4

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-4.1.1 | 1 | Unverified | Spring JSON responses and HTML observed. Check error and static response media types comprehensively. |
| v5.0.0-4.1.2 | 2 | Deployment | Verify HTTPS handling, consistent parsing, direct access restrictions and forwarding at ingress. ClientAddressTest covers application fallback. |
| v5.0.0-4.1.3 | 2 | Deployment | Verify HTTPS handling, consistent parsing, direct access restrictions and forwarding at ingress. ClientAddressTest covers application fallback. |
| v5.0.0-4.2.1 | 2 | Deployment | Verify HTTPS handling, consistent parsing, direct access restrictions and forwarding at ingress. ClientAddressTest covers application fallback. |
| v5.0.0-4.3.1 | 2 | N/A | No GraphQL. |
| v5.0.0-4.3.2 | 2 | N/A | No GraphQL. |
| v5.0.0-4.4.1 | 1 | N/A | No production WebSocket endpoint. Development hot reload excluded. |
| v5.0.0-4.4.2 | 2 | N/A | No production WebSocket endpoint. Development hot reload excluded. |
| v5.0.0-4.4.3 | 2 | N/A | No production WebSocket endpoint. Development hot reload excluded. |
| v5.0.0-4.4.4 | 2 | N/A | No production WebSocket endpoint. Development hot reload excluded. |

## V5

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-5.1.1 | 2 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.2.1 | 1 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.2.2 | 1 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.2.3 | 2 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.3.1 | 1 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.3.2 | 1 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.4.1 | 2 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.4.2 | 2 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |
| v5.0.0-5.4.3 | 2 | N/A | No untrusted file uploads, archive handling, file downloads or generated attachment names. Photos are URL fields. |

## V6

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-6.1.1 | 1 | Evidence | AUTH.md and RateLimitIT cover per-action IP, login and reset identifiers, change account budgets and Redis denial. |
| v5.0.0-6.1.2 | 2 | Evidence | AUTH.md lists both service names. PasswordValidator, BackendApplicationTests and auth.test.tsx check rejection. |
| v5.0.0-6.1.3 | 2 | Evidence | AUTH.md, SECURITY.md and ADR 0007 document local, Google and privileged access. |
| v5.0.0-6.2.1 | 1 | Evidence | PasswordValidator and newPasswordSchema allow 15–128 code points without character classes. Long Unicode regression tests. |
| v5.0.0-6.2.2 | 1 | Evidence | AuthService.changePassword requires current password and live session. AuthServiceSecurityTest and SessionIT. |
| v5.0.0-6.2.3 | 1 | Evidence | AuthService.changePassword requires current password and live session. AuthServiceSecurityTest and SessionIT. |
| v5.0.0-6.2.4 | 1 | Gap | No policy-matching common or breached password corpus. Add private local screening and update tests before the Level 2 target. |
| v5.0.0-6.2.5 | 1 | Evidence | PasswordValidator and newPasswordSchema allow 15–128 code points without character classes. Long Unicode regression tests. |
| v5.0.0-6.2.6 | 1 | Evidence | Masked inputs on login, registration and reset. BrowserJourney and auth.test.tsx. |
| v5.0.0-6.2.7 | 1 | Unverified | Password autocomplete and ordinary input events present. Verify paste and representative password managers. |
| v5.0.0-6.2.8 | 1 | Evidence | No trimming or forced periodic expiry. BackendApplicationTests checks exact long input and legacy verification. |
| v5.0.0-6.2.9 | 2 | Evidence | PasswordValidator and newPasswordSchema allow 15–128 code points without character classes. Long Unicode regression tests. |
| v5.0.0-6.2.10 | 2 | Evidence | No trimming or forced periodic expiry. BackendApplicationTests checks exact long input and legacy verification. |
| v5.0.0-6.2.11 | 2 | Evidence | AUTH.md lists both service names. PasswordValidator, BackendApplicationTests and auth.test.tsx check rejection. |
| v5.0.0-6.2.12 | 2 | Gap | No policy-matching common or breached password corpus. Add private local screening and update tests before the Level 2 target. |
| v5.0.0-6.3.1 | 1 | Evidence | AUTH.md and RateLimitIT cover per-action IP, login and reset identifiers, change account budgets and Redis denial. |
| v5.0.0-6.3.2 | 1 | Evidence | V1 creates no default accounts. V5 starts with zero current grants. |
| v5.0.0-6.3.3 | 2 | Gap | Certificate possession required for privileged operations only. Ordinary accounts remain single-factor. Plan general MFA before Level 2. |
| v5.0.0-6.3.4 | 2 | Unverified | Login and Google paths are explicit. Verify provider anti-abuse and assurance policy in deployment. |
| v5.0.0-6.4.1 | 1 | Evidence | MailOutbox derives activation proofs from a separate key and random job IDs. No hints or knowledge questions. |
| v5.0.0-6.4.2 | 1 | Evidence | MailOutbox derives activation proofs from a separate key and random job IDs. No hints or knowledge questions. |
| v5.0.0-6.4.3 | 2 | Evidence | SessionIT and BrowserJourney cover single use and revocation. Active grants prevent email recovery. |
| v5.0.0-6.4.4 | 2 | Deployment | Exercise independent re-identification, issuer revocation and fresh certificate enrollment using the operator guide. |
| v5.0.0-6.5.1 | 2 | Evidence | MailOutboxIT and SessionIT check account-bound single-use email proofs. HMAC over type, account and random UUID. |
| v5.0.0-6.5.2 | 2 | N/A | No low-entropy lookup secrets. Only digests of high-entropy proofs persist. |
| v5.0.0-6.5.3 | 2 | Evidence | MailOutboxIT and SessionIT check account-bound single-use email proofs. HMAC over type, account and random UUID. |
| v5.0.0-6.5.4 | 2 | Evidence | MailOutboxIT and SessionIT check account-bound single-use email proofs. HMAC over type, account and random UUID. |
| v5.0.0-6.5.5 | 2 | N/A | No out-of-band sign-in codes, SMS or TOTP. Separate activation and recovery links fall under 6.4. |
| v5.0.0-6.6.1 | 2 | N/A | No out-of-band sign-in codes, SMS or TOTP. Separate activation and recovery links fall under 6.4. |
| v5.0.0-6.6.2 | 2 | Evidence | MailOutboxIT and SessionIT check account-bound single-use email proofs. HMAC over type, account and random UUID. |
| v5.0.0-6.6.3 | 2 | N/A | No out-of-band sign-in codes, SMS or TOTP. Separate activation and recovery links fall under 6.4. |
| v5.0.0-6.8.1 | 2 | N/A | One Google OAuth provider using back-channel userinfo. No signed identity assertions or SAML. |
| v5.0.0-6.8.2 | 2 | N/A | One Google OAuth provider using back-channel userinfo. No signed identity assertions or SAML. |
| v5.0.0-6.8.3 | 2 | N/A | One Google OAuth provider using back-channel userinfo. No signed identity assertions or SAML. |
| v5.0.0-6.8.4 | 2 | Evidence | Google is treated as single-factor. V5 and UserSecurity require LOCAL for administration. |

## V7

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-7.1.1 | 2 | Evidence | Phase record documents fixed expiry, parallel device policy and independent provider sessions. |
| v5.0.0-7.1.2 | 2 | Evidence | Phase record documents fixed expiry, parallel device policy and independent provider sessions. |
| v5.0.0-7.1.3 | 2 | Evidence | Phase record documents fixed expiry, parallel device policy and independent provider sessions. |
| v5.0.0-7.2.1 | 1 | Evidence | JwtService verifies signed JWTs. SessionIT checks server rows, random replacement IDs and revocation. |
| v5.0.0-7.2.2 | 1 | Evidence | JwtService verifies signed JWTs. SessionIT checks server rows, random replacement IDs and revocation. |
| v5.0.0-7.2.3 | 1 | N/A | No opaque reference token issued to the client. |
| v5.0.0-7.2.4 | 1 | Evidence | JwtService verifies signed JWTs. SessionIT checks server rows, random replacement IDs and revocation. |
| v5.0.0-7.3.1 | 2 | Unverified | The fixed seven-day cap bounds inactivity. Establish and test a shorter risk-based idle limit. |
| v5.0.0-7.3.2 | 2 | Evidence | SessionIT.rotationKeepsTheOriginalDeadline checks inherited expiry and denial. |
| v5.0.0-7.4.1 | 1 | Evidence | SessionIT verifies family logout, suspension, credential changes and replay. All sessions end on password or grant changes. |
| v5.0.0-7.4.2 | 1 | Evidence | SessionIT verifies family logout, suspension, credential changes and replay. All sessions end on password or grant changes. |
| v5.0.0-7.4.3 | 2 | Evidence | SessionIT verifies family logout, suspension, credential changes and replay. All sessions end on password or grant changes. |
| v5.0.0-7.4.4 | 2 | Evidence | Dashboard logout exercised in BrowserJourney. |
| v5.0.0-7.4.5 | 2 | Unverified | Suspension ends sessions via V3. Verify a dedicated operator termination procedure for incidents. |
| v5.0.0-7.5.1 | 2 | Evidence | No email edits. Phone is not a recovery factor. Password change checks current credentials. Certificate changes require fresh approval. |
| v5.0.0-7.5.2 | 2 | Gap | No authenticated device list or selective remote logout. Add a device management flow before Level 2. |
| v5.0.0-7.6.1 | 2 | Unverified | Local logout does not close Google. Verify provider lifetime and forced reauthentication policy. |
| v5.0.0-7.6.2 | 2 | Evidence | Explicit login or Google button. Callback requires Spring authorization request state. |

## V8

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-8.1.1 | 1 | Evidence | users.md and SECURITY.md enumerate actions, audiences and allowed fields. ADR 0007 amends grants. |
| v5.0.0-8.1.2 | 2 | Evidence | users.md and SECURITY.md enumerate actions, audiences and allowed fields. ADR 0007 amends grants. |
| v5.0.0-8.2.1 | 1 | Evidence | Spring method checks and server DTOs. InfrastructureIT verifies grants, ownership denials and response keys. |
| v5.0.0-8.2.2 | 1 | Evidence | Spring method checks and server DTOs. InfrastructureIT verifies grants, ownership denials and response keys. |
| v5.0.0-8.2.3 | 2 | Evidence | Spring method checks and server DTOs. InfrastructureIT verifies grants, ownership denials and response keys. |
| v5.0.0-8.3.1 | 1 | Evidence | Spring method checks and server DTOs. InfrastructureIT verifies grants, ownership denials and response keys. |
| v5.0.0-8.4.1 | 2 | N/A | Single tenant. |

## V9

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-9.1.1 | 1 | Evidence | JwtService uses signed claims with an explicit HMAC algorithm list and configured keys only. SecuritySettingsTest. |
| v5.0.0-9.1.2 | 1 | Evidence | JwtService uses signed claims with an explicit HMAC algorithm list and configured keys only. SecuritySettingsTest. |
| v5.0.0-9.1.3 | 1 | Evidence | JwtService uses signed claims with an explicit HMAC algorithm list and configured keys only. SecuritySettingsTest. |
| v5.0.0-9.2.1 | 1 | Evidence | Required expiration plus server deadline and distinct purpose keys. SecuritySettingsTest and SessionIT. |
| v5.0.0-9.2.2 | 2 | Evidence | Required expiration plus server deadline and distinct purpose keys. SecuritySettingsTest and SessionIT. |
| v5.0.0-9.2.3 | 2 | Unverified | Only one service. No explicit audience claim. Verify exclusive per-service keys or add audience validation before sharing tokens. |
| v5.0.0-9.2.4 | 2 | N/A | No shared signing key for different token uses. |

## V10

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-10.1.1 | 2 | Evidence | GoogleLoginIT and OAuth2SuccessHandler keep provider credentials server-side. Only verified subjects accepted. |
| v5.0.0-10.1.2 | 2 | Evidence | GoogleLoginIT and OAuth2SuccessHandler keep provider credentials server-side. Only verified subjects accepted. |
| v5.0.0-10.2.1 | 2 | Unverified | Spring stores the authorization request and checks state. GoogleLoginIT covers a valid round trip. Add denied-state coverage. |
| v5.0.0-10.2.2 | 2 | N/A | One authorization server. |
| v5.0.0-10.3.1 | 2 | N/A | API consumes local session tokens only. No OAuth resource server. |
| v5.0.0-10.3.2 | 2 | N/A | API consumes local session tokens only. No OAuth resource server. |
| v5.0.0-10.3.3 | 2 | N/A | API consumes local session tokens only. No OAuth resource server. |
| v5.0.0-10.3.4 | 2 | N/A | API consumes local session tokens only. No OAuth resource server. |
| v5.0.0-10.4.1 | 1 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.2 | 1 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.3 | 1 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.4 | 1 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.5 | 1 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.6 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.7 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.8 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.9 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.10 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.4.11 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.5.1 | 2 | N/A | No OIDC ID token or back-channel logout. Google scopes are email and profile. |
| v5.0.0-10.5.2 | 2 | N/A | No OIDC ID token or back-channel logout. Google scopes are email and profile. |
| v5.0.0-10.5.3 | 2 | N/A | No OIDC ID token or back-channel logout. Google scopes are email and profile. |
| v5.0.0-10.5.4 | 2 | N/A | No OIDC ID token or back-channel logout. Google scopes are email and profile. |
| v5.0.0-10.5.5 | 2 | N/A | No OIDC ID token or back-channel logout. Google scopes are email and profile. |
| v5.0.0-10.6.1 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.6.2 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.7.1 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.7.2 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |
| v5.0.0-10.7.3 | 2 | N/A | RideConnect is an OAuth client. Provider administration and consent services are external. |

## V11

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-11.1.1 | 2 | Unverified | ADR 0005, ADR 0007 and phase record cover application keys. Assign rotation owners and inventory deployed keys. |
| v5.0.0-11.1.2 | 2 | Unverified | ADR 0005, ADR 0007 and phase record cover application keys. Assign rotation owners and inventory deployed keys. |
| v5.0.0-11.2.1 | 2 | Evidence | JCA SHA-256, HMAC, Spring password encoders and JJWT. SecuritySettingsTest and BackendApplicationTests. |
| v5.0.0-11.2.2 | 2 | Unverified | Versioned password format and standard libraries. Verify deployed key strength, rotation and TLS choices. |
| v5.0.0-11.2.3 | 2 | Unverified | Versioned password format and standard libraries. Verify deployed key strength, rotation and TLS choices. |
| v5.0.0-11.3.1 | 1 | N/A | No application-managed reversible data encryption. Storage and transport encryption need deployment verification. |
| v5.0.0-11.3.2 | 1 | N/A | No application-managed reversible data encryption. Storage and transport encryption need deployment verification. |
| v5.0.0-11.3.3 | 2 | N/A | No application-managed reversible data encryption. Storage and transport encryption need deployment verification. |
| v5.0.0-11.4.1 | 1 | Evidence | JCA SHA-256, HMAC, Spring password encoders and JJWT. SecuritySettingsTest and BackendApplicationTests. |
| v5.0.0-11.4.2 | 2 | Evidence | JCA SHA-256, HMAC, Spring password encoders and JJWT. SecuritySettingsTest and BackendApplicationTests. |
| v5.0.0-11.4.3 | 2 | Evidence | JCA SHA-256, HMAC, Spring password encoders and JJWT. SecuritySettingsTest and BackendApplicationTests. |
| v5.0.0-11.4.4 | 2 | N/A | No encryption keys derived from user passwords. |
| v5.0.0-11.5.1 | 2 | Evidence | Random UUIDs for sessions and mail jobs, JCA salt generation, Node crypto.randomBytes in launcher. |
| v5.0.0-11.6.1 | 2 | Unverified | Versioned password format and standard libraries. Verify deployed key strength, rotation and TLS choices. |

## V12

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-12.1.1 | 1 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.1.2 | 2 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.1.3 | 2 | Evidence | InfrastructureIT and TestTls use a dedicated trust store and check per-grant pinning. Repeat with production issuer and revocation. |
| v5.0.0-12.2.1 | 1 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.2.2 | 1 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.3.1 | 2 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.3.2 | 2 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.3.3 | 2 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |
| v5.0.0-12.3.4 | 2 | Deployment | Verify protocol, cipher, chain, hostname and encrypted transport on every external and internal connection. SMTP requires STARTTLS and hostname checking. |

## V13

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-13.1.1 | 2 | Unverified | Service map and local ports in LOCAL_DEVELOPMENT.md. Complete a production traffic matrix. |
| v5.0.0-13.2.1 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.2.2 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.2.3 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.2.4 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.2.5 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.3.1 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.3.2 | 2 | Deployment | Verify network policy, runtime identity, non-default credentials, egress, secrets isolation and vault rotation. RestrictedWebIT covers DB permissions locally. |
| v5.0.0-13.4.1 | 1 | Deployment | Check deployed images, debug flags, directory listing, TRACE, management routes and edge defaults. check-package.sh covers the JAR only. |
| v5.0.0-13.4.2 | 2 | Deployment | Check deployed images, debug flags, directory listing, TRACE, management routes and edge defaults. check-package.sh covers the JAR only. |
| v5.0.0-13.4.3 | 2 | Deployment | Check deployed images, debug flags, directory listing, TRACE, management routes and edge defaults. check-package.sh covers the JAR only. |
| v5.0.0-13.4.4 | 2 | Deployment | Check deployed images, debug flags, directory listing, TRACE, management routes and edge defaults. check-package.sh covers the JAR only. |
| v5.0.0-13.4.5 | 2 | Deployment | Check deployed images, debug flags, directory listing, TRACE, management routes and edge defaults. check-package.sh covers the JAR only. |

## V14

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-14.1.1 | 2 | Unverified | Phase record maps sensitive fields. Confirm retention, storage protection, deletion and backup policy. |
| v5.0.0-14.1.2 | 2 | Unverified | Phase record maps sensitive fields. Confirm retention, storage protection, deletion and backup policy. |
| v5.0.0-14.2.1 | 1 | Evidence | AuthController accepts credentials and proofs in JSON or cookies. BrowserJourney checks fragment recovery. OAuth code handling needs ingress redaction. |
| v5.0.0-14.2.2 | 2 | Evidence | InfrastructureIT checks Redis keys and public-only summaries. Private reads bypass cache. Verify edge cache configuration separately. |
| v5.0.0-14.2.3 | 2 | Unverified | No analytics dependency. Confirm third-party data handling for optional provider, relay, avatar host and deployed observability. |
| v5.0.0-14.2.4 | 2 | Unverified | Phase record maps sensitive fields. Confirm retention, storage protection, deletion and backup policy. |
| v5.0.0-14.3.1 | 1 | Unverified | BrowserJourney confirms cookie clearing and second-tab denial on reload. Verify stale tabs, offline logout and browser history. |
| v5.0.0-14.3.2 | 2 | Unverified | Spring Security cache controls enabled. Verify no-store for all authenticated routes through hosting layers. |
| v5.0.0-14.3.3 | 2 | Evidence | Session state uses HttpOnly cookies and React memory. No account tokens placed in persistent JS storage. |

## V15

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-15.1.1 | 1 | Evidence | Phase record specifies advisory review deadlines and responsibility. |
| v5.0.0-15.1.2 | 2 | Unverified | POM and lockfile inventory scanned. Produce release SBOM including bundled, native and image components. |
| v5.0.0-15.1.3 | 2 | Evidence | Phase record identifies hashing, mail and directory costs. RateLimitIT, MailOutboxIT and InfrastructureIT exercise bounds. |
| v5.0.0-15.2.1 | 1 | Unverified | See dependency record for current mitigated advisory. Confirm release SBOM and outstanding dates before deployment. |
| v5.0.0-15.2.2 | 2 | Unverified | RateLimitIT verifies authentication budgets. Measure aggregate load and set global limits including OAuth and directory traffic. |
| v5.0.0-15.2.3 | 2 | Unverified | Review production images for extra tools. Confirm devtools exclusion in the packaged runtime. |
| v5.0.0-15.3.1 | 1 | Evidence | InfrastructureIT checks keys per audience, rejects extra account fields and observes stored state. |
| v5.0.0-15.3.2 | 2 | Unverified | Only configured OAuth destinations. Verify redirect policy for provider clients. |
| v5.0.0-15.3.3 | 2 | Evidence | InfrastructureIT checks keys per audience, rejects extra account fields and observes stored state. |
| v5.0.0-15.3.4 | 2 | Deployment | Verify HTTPS handling, consistent parsing, direct access restrictions and forwarding at ingress. ClientAddressTest covers application fallback. |
| v5.0.0-15.3.5 | 2 | Unverified | DTOs, Zod and strict TypeScript. Check coercion and object merging across new inputs. |
| v5.0.0-15.3.6 | 2 | Unverified | DTOs, Zod and strict TypeScript. Check coercion and object merging across new inputs. |
| v5.0.0-15.3.7 | 2 | Unverified | DirectoryQuery rejects repeated parameters. Check duplicate JSON keys and gateway behavior separately. |

## V16

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-16.1.1 | 2 | Unverified | Phase record lists event sources. Complete correlation and event metadata for privileged operations. |
| v5.0.0-16.2.1 | 2 | Unverified | Phase record lists event sources. Complete correlation and event metadata for privileged operations. |
| v5.0.0-16.2.2 | 2 | Deployment | Verify time synchronization, restricted log destinations, protected remote transport, tamper resistance and retention. |
| v5.0.0-16.2.3 | 2 | Deployment | Verify time synchronization, restricted log destinations, protected remote transport, tamper resistance and retention. |
| v5.0.0-16.2.4 | 2 | Deployment | Verify time synchronization, restricted log destinations, protected remote transport, tamper resistance and retention. |
| v5.0.0-16.2.5 | 2 | Unverified | SecuritySettingsTest and MailOutboxIT check exception redaction. Review ORM, edge URL and log encoding behavior in deployment. |
| v5.0.0-16.3.1 | 2 | Unverified | Login, replay, recovery, grants and denial signals exist. Complete coverage for logout, rotations and provider events. |
| v5.0.0-16.3.2 | 2 | Evidence | UserSecurity logs privileged decisions by account, method and route. GlobalExceptionHandler handles owner denial. |
| v5.0.0-16.3.3 | 2 | Unverified | Login, replay, recovery, grants and denial signals exist. Complete coverage for logout, rotations and provider events. |
| v5.0.0-16.3.4 | 2 | Evidence | Class-only request and scheduler errors, rate-store outage and bounded mail failure signals. SecuritySettingsTest and RateLimitIT. |
| v5.0.0-16.4.1 | 2 | Unverified | SecuritySettingsTest and MailOutboxIT check exception redaction. Review ORM, edge URL and log encoding behavior in deployment. |
| v5.0.0-16.4.2 | 2 | Deployment | Verify time synchronization, restricted log destinations, protected remote transport, tamper resistance and retention. |
| v5.0.0-16.4.3 | 2 | Deployment | Verify time synchronization, restricted log destinations, protected remote transport, tamper resistance and retention. |
| v5.0.0-16.5.1 | 2 | Evidence | GlobalExceptionHandler returns generic 500. DirectoryQuery and GoogleLoginIT cover safe errors. |
| v5.0.0-16.5.2 | 2 | Evidence | Redis interruption fails closed. SessionIT observes rollback and committed denials. MailOutboxIT covers lease recovery. |
| v5.0.0-16.5.3 | 2 | Evidence | Redis interruption fails closed. SessionIT observes rollback and committed denials. MailOutboxIT covers lease recovery. |

## V17

| Requirement | Level | Status | Evidence, reason or follow-up |
| --- | --- | --- | --- |
| v5.0.0-17.1.1 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.2.1 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.2.2 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.2.3 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.2.4 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.3.1 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
| v5.0.0-17.3.2 | 2 | N/A | No WebRTC, TURN, signaling or media server. |
