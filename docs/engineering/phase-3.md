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

A2 is next. A3–A5 remain open. The first-publication prompt and account transition have no trip route yet. Wire them together in R2/R5 when implementing publication. License entry alone does not establish license authenticity.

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

## A5 · 2026-12-29

Local follow-up to `2350c09` on `fix/session-rotation` from main `5587e8f`. The [browser contract](../../frontend/src/lib/auth/README.md#browser-boundary) makes Google opt-in at build time. The server checks verified identity and rejects conflicting accounts without linking them. Only the owner session supplies profile data. The dashboard shows actual account status and supports profile completion. Callback details, unsafe avatar URLs and markup in names are untrusted. Removed unused dependencies and Vercel Analytics. Per-request script nonces require dynamic rendering. Inline styles remain enabled.

A shared refresh promise coordinates a tab. Web Locks coordinate tabs and each lock holder rechecks the session before rotating. This costs an extra owner request on expiry. Browsers without Web Locks can still race across tabs and trigger the [strict replay policy](adr/0004-session-lifecycle.md). Failed password login never triggers a refresh.

### Local verification

- Java 21 with only HOME and PATH inherited. In backend, `./mvnw -o -B -ntp clean spotless:check verify` passed 74 unit/context and 35 integration tests. Root `bash scripts/ci/check-package.sh` passed. The suite includes 12 PostgreSQL session cases and three [loopback Google cases](../../backend/src/test/java/com/example/RideConnect/GoogleLoginIT.java) using in-memory H2. Verified successful sign-in, refusal of unverified email and rejection of an email conflict without changing the local account, issuing cookies or revealing its provider. No private settings, live Google calls or real mail.
- Node 22.24.0 in an isolated frontend copy. `npm ci --ignore-scripts --offline --no-audit`, `npm run lint`, `npm run format:check`, `npm run typecheck` and `npm run test:coverage` passed with 21 tests.
- [Playwright](../../frontend/e2e/sign-in.spec.ts) passed via `PLAYWRIGHT_EXECUTABLE_PATH=/usr/bin/brave bash scripts/ci/browser.sh` with a production Next build, loopback API, disposable PostgreSQL and Redis. Verified keyboard navigation, labeled fields, error announcement, mobile width, successful login, escaped text, rejected avatar URL, changing CSP nonce, browser headers, HttpOnly cookies and 403 without write proof. Both tabs observed 401 before one rotation. After logout, both lost access and PostgreSQL had two refresh rows with zero active. Synthetic screenshots stayed outside Git. [Reproduction](../../LOCAL_DEVELOPMENT.md#browser-journey).
- `npm run test:dev`, `npm run test:hooks`, `docker compose --env-file .env.example config --quiet` and actionlint passed. `bash scripts/ci/check-dependencies.sh origin/main` reported zero new manifest/package/advisory combinations and 214 inherited findings. The [roadmap](ROADMAP.md#phase-3--account-integrity-and-architecture) tracks triage.

### Integration and recovery

Six local commits cover A2.1, A2.2, A2.3, A3, A4 and A5 in order. No new remote branch, PR, hosted run or settings change. Preserve master at `a8d2773`. Seek approval before publishing each focused change. Include migration notes and synthetic UI screenshots as applicable. Require maintainer review and green checks on each current revision, then verify the resulting main CI after each approved squash merge.

Stop old writers and workers for V3 and V4. Provision an independent `MAIL_TOKEN_SECRET` for application and workers, reissue old links and deploy the API and client together for write proof, JSON bodies and fragment links. Keep incompatible versions offline and roll forward on failure. Rebuild the client for the correct API origin and Google flag. See [ADR 0005](adr/0005-mail-delivery.md) for uncertain delivery and lease recovery. Review database identities, privileged MFA and recovery, expired pending signups and prolonged worker outages before release. Phase 3.5 remains a separate session before Phase 4.

## Publication · 2026-12-30

The maintainer requested one PR for A2–A5. `git ls-remote origin` confirmed main at `5587e8f` and no remote feature branch despite a local tracking ref. [PR #12](https://github.com/4d3m2/RideConnect/pull/12) had closed unmerged at `178aa8a`. Its [Conventions log](https://github.com/4d3m2/RideConnect/actions/runs/52589811306/job/162728082400) showed an invalid title. Checked the replacement title with `npm run check:message` and all six implementation commits with `npm run check:message -- --from origin/main --to HEAD`. Both passed.

A normal push of `fix/session-rotation` passed Spotless, ESLint and Prettier. `gh pr view 13` confirmed [PR #13](https://github.com/4d3m2/RideConnect/pull/13) open against main. Conventions and Scans passed in the [opening run](https://github.com/4d3m2/RideConnect/actions/runs/52720190159). A follow-up adds the [synthetic review screenshots](../../LOCAL_DEVELOPMENT.md#browser-journey) to PR runs and updates these records. Check the latest head independently of #12. Review the six implementation commits in order. No merge or hosted settings change was authorized. Master remains `a8d2773`.

## Integration · 2026-12-31

**Phase 3 closed.** The maintainer confirmed review of the final diff, tests and recovery plan with no known account blockers. `gh pr view 13` and `gh api graphql` showed no review decision, submitted reviews, outstanding review requests, comments or review threads. The [solo workflow](adr/0001-delivery.md) permits self-review.

**Squash.** GitHub merged [#13](https://github.com/4d3m2/RideConnect/pull/13) on December 30 at 10:01 UTC. The six A2–A5 commits and screenshot follow-up on `fix/session-rotation` ended at `9ea4100`. [Main commit 1169d33](https://github.com/4d3m2/RideConnect/commit/1169d33f05d36ca50e59abb11c28487f14a0b60e) has the checked title plus `(#13)` and only one parent, PR base `5587e8f`. GitHub and local Git agreed on tree `2a24093` for both head and squash. Local main, origin/main and GitHub main matched. GitHub had no feature or master ref. Local master remains `a8d2773`.

**Hosted checks.** `gh pr checks 13`, `gh run view 52720509059` and `gh run view 52726546539` confirmed Conventions, Backend, Frontend and Scans passed on both the [final PR run](https://github.com/4d3m2/RideConnect/actions/runs/52720509059) at `9ea4100` and [main push](https://github.com/4d3m2/RideConnect/actions/runs/52726546539) at `1169d33`. Both ran the loopback browser journey. The final PR run passed the title check and synthetic screenshot upload before merge, superseding cancelled run `52720455898`. GitGuardian also passed on the PR.

**Local checks.** `git diff --exit-code 9ea4100 1169d33` was empty. `git diff --check 5587e8f...9ea4100` and `git diff --check 5587e8f..1169d33` passed. `npm run check:message` passed for the PR title and both ranges from `5587e8f` to the head and squash. Only V3 and V4 were added to the migration directory. V1 and V2 were unchanged. This documentation update on `docs/phase-3-integration` from `1169d33` passed local Markdown target, heading and whitespace checks. No new PR, hosted changes or local runtime rerun.

**Next.** Carry the [release follow-ups](ROADMAP.md#phase-3--account-integrity-and-architecture) and [V3/V4 rollout plan](#integration-and-recovery) into the handoff. Begin [Phase 3.5](ROADMAP.md#phase-35--security-review) in a separate chat. Phase 4 remains gated.
