# Phase 3 · Account integrity and architecture

## A1 · 2026-12-29

**Integration.** GitHub read-back confirmed [PR #9](https://github.com/4d3m2/RideConnect/pull/9) squash merged five commits onto `41fb62d`. The PR head `0e2a28d` and the one-parent main commit `58e74f0` share tree `442d43b`. [Main push CI](https://github.com/4d3m2/RideConnect/actions/runs/51186810565) succeeded. The clean local and remote main matched. Local master remains `a8d2773`.

**Delivery.** [PR #10](https://github.com/4d3m2/RideConnect/pull/10) from `fix/account-audiences` was squash merged onto `58e74f0` as `3140e2c`. The [PR checks](https://github.com/4d3m2/RideConnect/actions/runs/52515883661) passed at `4dd5c2f`. That head and the squash commit share tree `b9e1c12`. Conventions, Backend, Frontend and Scans passed on the [main push](https://github.com/4d3m2/RideConnect/actions/runs/52518733501).

**Policy.** [ADR 0003](adr/0003-account-access.md) documents passenger-only signup, explicit operator approval, current session authorization and first publication. The old alternate creation route and role listing are retired. [Account API](../../backend/src/main/java/com/example/RideConnect/docs/users.md) documents the breaking contracts. V2 preserves V1, starts with zero trusted admins and records grants and revocations separately from historical roles. The [server procedure](../../LOCAL_DEVELOPMENT.md#administrator-access) requires a verified existing account for a grant. No new passwords, pay data or role choices are collected.

### Evidence

- Java 21 with only HOME and PATH inherited. `(cd backend && ./mvnw -o -B -ntp clean spotless:check verify)` passed 73 unit/context and 9 integration tests. `bash scripts/ci/check-package.sh` passed. Obsolete tests for the removed creation and role-list paths were replaced with HTTP denial, privilege, cache and publication checks.
- Disposable PostgreSQL 16 and Redis 7, synthetic settings, loopback HTTP and Google provider, disabled mail worker and mocked delivery. Verified both migrations, signup and rejected fields, owner-only edits, permissions, response allowlists, actual cache hits, eviction and legacy-key isolation. Verified the bundled SQL script, rejected grants, stale sessions, invalidated reset links, grant history, revocation, legacy admin denial and a restricted role denied insert, update and delete on grants. Tested license and driver access on commit and rollback independently of trips.
- Node 22.24.0. In an isolated copy without private environment files, `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm run test:coverage` (16 tests) and `NEXT_TELEMETRY_DISABLED=1 npm run build` (10 static pages) passed in frontend. After a sandboxed compiler stall, a fresh isolated build passed outside the sandbox. Headless Brave showed registration and the dashboard without role labels using synthetic loopback data. Screenshots stayed outside Git. This was a rendering check. The sign-in journey remains A5.
- `npm run test:dev`, staged checks, Commitlint on the proposed squash title, pre-push backend and frontend checks, local Markdown link checks and `git diff --check main...HEAD` passed.

### Outstanding work

The maintainer confirmed the app is undeployed. Provision separate database identities and review operator authentication, privileged account recovery and MFA before release. Local development still uses one database owner. Require a maintenance window for grants until A2 covers concurrent issuance. Review existing role rows privately if upgrading. Keep old servers offline and roll forward on failure. Never restore public account creation as a rollback.

A2 is next. A3–A5 remain open. The first-publication prompt and account transition have no trip route yet. Wire them together in R2/R5 when recovering publishing. License entry alone does not establish license authenticity.

## Security planning · 2026-12-29

The maintainer approved integrating security work into [A2–A5](ROADMAP.md#phase-3--account-integrity-and-architecture) and requiring a separate [Phase 3.5 review](ROADMAP.md#phase-35--security-review) before R1. Use the updated Definition of Done and PR template in every phase. Record evidence against the chosen ASVS version. No security rating or conformance claim is implied.

The documentation branch `docs/security-roadmap` starts at `3140e2c`. GitHub PR and commit metadata, `git show -s --format='%H %T' 4dd5c2f` and `gh run view 52518733501` confirmed the A1 integration above. Local and remote main matched. Preserved master at `a8d2773`. Checked local Markdown targets and headings, roadmap order, task status and `git diff --check`. No application changes or runtime tests in this planning update.

Published the plan in [PR #11](https://github.com/4d3m2/RideConnect/pull/11), open at handoff. Check `gh pr checks 11` on its latest revision and verify the resulting main push after integration. Start A2.1 by observing committed session state in a separate PostgreSQL transaction after each refresh outcome. Keep the grant maintenance window until the concurrent issuance cases are verified. No A2 or Phase 3.5 checks have been marked complete.

## A2.1 · 2026-12-29

GitHub CLI read-back confirmed [#11](https://github.com/4d3m2/RideConnect/pull/11) squash merged onto `3140e2c` as `5587e8f`. PR head `f1b9a6b` and main share tree `7b1ce09`. [Main push CI passed](https://github.com/4d3m2/RideConnect/actions/runs/52524953869). Local work on `fix/session-rotation` starts there. No new PR. Preserve master at `a8d2773`.

[SessionIT](../../backend/src/test/java/com/example/RideConnect/SessionIT.java) initially failed seven of nine PostgreSQL cases, including two successful rotations and rolled-back replay revocation. [ADR 0004](adr/0004-session-lifecycle.md) records V3 rollout and tradeoffs. Independent observations now cover the concurrent winner and subsequent account-wide rejection, rollback, stale-device logout, password change during refresh, reset replay, suspension and reactivation, operator SQL blocked by concurrent sign-in and rotation for both grant and revoke, and provider rechecks. V1 and V2 unchanged. Replaying an old credential can force another sign-in. The grant window remains necessary on older deployments.

Java 21 with only HOME and PATH inherited, synthetic test profile, disposable PostgreSQL 16 and Redis 7, disabled delivery and loopback OAuth. In backend, `./mvnw -o -B -ntp clean spotless:apply spotless:check verify` passed 73 unit/context and 21 integration tests. Root `bash scripts/ci/check-package.sh` passed.

## A2.2 · 2026-12-29

Local follow-up to `b2c6142`. [Browser rules](../../backend/src/main/java/com/example/RideConnect/docs/AUTH.md#browser-writes-and-proxies) change the API contract. Release the shared client with the server. Keep the old pair offline on failure and correct origin or ingress configuration before retrying. The custom header relies on strict preflight. XSS remains a separate risk.

The targeted Maven run with `-Dit.test=BrowserIT,SecureBrowserIT,InfrastructureIT -Dtest=BackendApplicationTests verify` passed all 12 HTTP/database cases and the context test. The final formatting check saw concurrent edits. Ran `spotless:apply -Dtest=ClientAddressTest test` successfully. Full verification follows in A2.3. Covered denied login, signup, logout, refresh and deletion, stored state, preflight and development/secure cookie attributes and clearing over loopback. `npm run test:dev` passed. Actual browser journey belongs to A5.

## A2.3 · 2026-12-29

Local follow-up to `7b7c52f`. [Authentication throttling](../../backend/src/main/java/com/example/RideConnect/docs/AUTH.md#authentication-throttling) documents per-IP and recovery email budgets and risks. Deploy both clients together for reset request JSON. Restore Redis scripting on 503. Keep denied requests out of business transactions. The integration suite exercised real Redis counters, forced window expiry, independent trusted clients, normalized identifiers and denial/restoration of scripting permissions on the disposable instance. A separate unit test covers untrusted and malformed forwarding. Same clean Maven command as A2.1 passed 74 unit/context and 27 integration tests, including A2.2. Added a two-second connection bound alongside the command timeout for the next full run.

## A3 · 2026-12-29

Local follow-up to `b9fdf7a`. [ADR 0005](adr/0005-mail-delivery.md) covers V4, key provisioning, channel isolation, expiry and dead job recovery. Verification now takes JSON and both mail links use fragments. Coordinate clients and reissue pre-upgrade links. Existing local settings require a new independent mail key. No private file was used.

Offline Maven `-Dtest=EmailServiceTest -Dit.test=MailOutboxIT,InfrastructureIT verify` passed 7 mail units and 11 integrations. After adding startup key checks and a fresh JDBC connection and worker, `-Dtest=BackendApplicationTests -Dit.test=MailOutboxIT verify` passed one context and four mail cases. Verified rollback invisibility, durable committed work after reconnect, lease recovery, bounded failure, explicit replay, purge, invalidated and expired links, single use and captured logs with a synthetic exception containing the proof. Interruption was simulated at transaction and lease boundaries. No process kill, actual SMTP or inbox delivery. `npm run test:dev` and isolated frontend `npm run test:coverage` passed. Pending signup reissue and operations during worker downtime remain release considerations.

## A4 · 2026-12-29

Local follow-up to `e719740`. [ADR 0006](adr/0006-capability-boundaries.md) identifies remaining legacy dependencies, migration conventions and recovery. Replaced the legacy list tests with directory policy, compiled dependency and PostgreSQL HTTP cases. Denied malformed, repeated and unknown parameters, checked safe errors and grants, selected driver-only license fields, and bound limit and offset. The architecture check prohibits application process launches.

The full suite passed 74 unit/context and 32 integration tests before the final formatting step saw the new upgrade fixture. Offline `spotless:apply -Dtest=ArchitectureTest,DirectoryTest -Dit.test=InfrastructureIT verify` then passed 4 unit and 10 integration cases including clean creation and upgrade from populated V2 to V4 in a second disposable database. Confirmed old devices remain distinct and suspension invalidates them.
