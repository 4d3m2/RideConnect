# Phase 3 · Account integrity and architecture

## A1 · 2026-12-29

**Integration.** GitHub read-back confirmed [PR #9](https://github.com/4d3m2/RideConnect/pull/9) squash merged five commits onto `41fb62d`. The PR head `0e2a28d` and the one-parent main commit `58e74f0` share tree `442d43b`. [Main push CI](https://github.com/4d3m2/RideConnect/actions/runs/51186810565) succeeded. The clean local and remote main matched. Local master remains `a8d2773`.

**Delivery.** [PR #10](https://github.com/4d3m2/RideConnect/pull/10) is open from `fix/account-audiences` based on `58e74f0`. Implementation commit `6fdab99` and this record belong to the same PR. No merge, deployment, live database operation or settings change. Check CI on the latest revision with `gh pr checks 10`.

**Policy.** [ADR 0003](adr/0003-account-access.md) documents passenger-only signup, explicit operator approval, current session authorization and first publication. The old alternate creation route and role listing are retired. [Account API](../../backend/src/main/java/com/example/RideConnect/docs/users.md) documents the breaking contracts. V2 preserves V1, starts with zero trusted admins and records grants and revocations separately from historical roles. The [server procedure](../../LOCAL_DEVELOPMENT.md#administrator-access) requires a verified existing account for a grant. No new passwords, pay data or role choices are collected.

### Evidence

- Java 21 with only HOME and PATH inherited. `(cd backend && ./mvnw -o -B -ntp clean spotless:check verify)` passed 73 unit/context and 9 integration tests. `bash scripts/ci/check-package.sh` passed. Obsolete tests for the removed creation and role-list paths were replaced with HTTP denial, privilege, cache and publication checks.
- Disposable PostgreSQL 16 and Redis 7, synthetic settings, loopback HTTP and Google provider, disabled mail worker and mocked delivery. Verified both migrations, signup and rejected fields, owner-only edits, permissions, response allowlists, actual cache hits, eviction and legacy-key isolation. Verified the bundled SQL script, rejected grants, stale sessions, invalidated reset links, grant history, revocation, legacy admin denial and a restricted role denied insert, update and delete on grants. Tested license and driver access on commit and rollback independently of trips.
- Node 22.24.0. In an isolated copy without private environment files, `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm run test:coverage` (16 tests) and `NEXT_TELEMETRY_DISABLED=1 npm run build` (10 static pages) passed in frontend. After a sandboxed compiler stall, a fresh isolated build passed outside the sandbox. Headless Brave showed registration and the dashboard without role labels using synthetic loopback data. Screenshots stayed outside Git. This was a rendering check. The sign-in journey remains A5.
- `npm run test:dev`, staged checks, Commitlint on the proposed squash title, pre-push backend and frontend checks, local Markdown link checks and `git diff --check main...HEAD` passed.

### Outstanding work

The maintainer confirmed the app is undeployed. Provision separate database identities and review operator authentication, privileged account recovery and MFA before release. Local development still uses one database owner. Require a maintenance window for grants until A2 covers concurrent issuance. Review existing role rows privately if upgrading. Keep old servers offline and roll forward on failure. Never restore public account creation as a rollback.

A2 is next following review and integration of #10. A3–A5 remain open. The first-publication prompt and account transition have no trip route yet. Wire them together in R2/R5 when recovering publishing. License entry alone does not establish license authenticity.
