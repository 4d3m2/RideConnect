# Engineering backlog

Use [HANDOFF.md](HANDOFF.md) for the current starting point and [Phase 0](phase-0.md) for evidence. The maintainer wants one phase per chat. Complete the phase's acceptance criteria or leave an explicit checkpoint to resume it. Work items can span multiple PRs. Preserve the IDs when splitting work.

**Priority.** P0 blocks its delivery milestone or a safe release. P1 is required engineering work. P2 is a product candidate. Within a phase, follow dependencies first. Each phase starts after the prior phase's exit criteria unless the maintainer changes the order. A checked item records verified work. PR and deployment state are tracked separately.

## Phase 0 · Assessment

- [x] **B0** Compare both refs, reproduce the baseline, identify risks, define the workflow, record decisions and create a handoff. [Evidence](phase-0.md) · [Delivery ADR](adr/0001-delivery.md) · [Architecture ADR](adr/0002-architecture.md)

## Phase 1 local workflow and repository conventions

- [x] **G1 · P1** Establish a repeatable root install. Check Java 21, Node 22, npm, root and frontend lockfiles, Husky activation and available scripts. Document clean installation and the effects of each hook. Keep frontend and root dependencies distinct.
- [x] **G2 · P1 · after G1** Implement Commitlint, Husky and lint-staged to match [the contribution rules](../../CONTRIBUTING.md). Validate commit subjects, run fast checks on staged files, and use a pre-push hook for relevant heavier checks. Provide a safe path for backend checks without developer secrets, coordinated with C1. Until C1, explicitly document which checks can run. Keep CI authoritative.
- [x] **G3 · P1 · after G1** Add issue and PR templates with acceptance examples, risks, tests, migration and rollback notes. Document naming, squash titles, solo review and how to reproduce failures. Define the same validation commands for local and future CI use.

**Exit.** In a disposable Git fixture or worktree, prove a valid commit succeeds, an invalid message fails, a lint failure stops a commit, partially staged and unrelated files remain intact, and docs-only work runs without credentials. Demonstrate a failing pre-push check without publishing. Record commands and changed files. Defer hosted settings to Phase 2. [Local verification](phase-1.md)

**Follow-up.** Confirm where the prototype is backed up before any branch cleanup. The remote did not advertise the local `master` tip during the Phase 1 check.

## Phase 2 · CI and main protection

**2026-12-22.** [C1–C4 verified](phase-2.md) on [PR #8](https://github.com/4d3m2/RideConnect/pull/8). C5 enabled squash-only PR merges, PR-title defaults and automatic merged-branch cleanup. The remaining enforcement has a recorded plan exception. Private branch protection and rulesets returned 403. Follow the [manual safeguards](phase-2.md#c5-and-manual-enforcement) until enforcement is available.

**C3 follow-up.** The post-merge push failed on an immediate Redis eviction assertion. [PR #9](https://github.com/4d3m2/RideConnect/pull/9) verifies eventual writes and eviction with a five-second bound. The [startup follow-up](phase-2.md#local-startup-follow-up--2026-12-22) verified local registration through Mailpit and a loopback Google callback. The maintainer confirmed external inbox delivery and Google sign-in. [Main push CI passed](https://github.com/4d3m2/RideConnect/actions/runs/51186810565) after integration. Brief stale reads remain possible with the current asynchronous cache writer.

**Follow-up.** Triage inherited OSV advisories in a dedicated dependency update. CI reports existing findings and blocks new manifest/package/advisory combinations.

- [x] **C1 · P0** Make tests self-contained. Move private runtime settings outside packaged resources. Supply safe, tracked test defaults. Correct profile keys and explicitly disable outbound jobs for tests. A clean checkout passes without a private file, SMTP or developer services. Production startup rejects missing required secrets. Inspect the packaged artifact.
- [x] **C2 · P0** Port the four focused TypeScript fixes from `master`. Test malformed OAuth callbacks, null profile data and password reset. `tsc --noEmit` and `npm run build` pass. Avoid dependencies on future trip routes.
- [x] **C3 · P1 · after C1** Introduce isolated PostgreSQL and Redis integration tests using Testcontainers. Test empty-schema Flyway migration, schema validation, cache hit and eviction. Provide local PostgreSQL, Redis and Mailpit Compose services with an example environment, health checks and isolated volumes. Avoid collisions with existing host ports.
- [x] **C4 · P0 · after C1–C3** Add GitHub Actions with least-privilege permissions, stable check names and locked installs. Validate new commits and PR title, Java formatting, build, unit and integration tests, frontend lint, formatting, types, tests and build. Publish coverage and scan dependencies and secrets. Prove a deliberately failing fixture fails each relevant check and a clean PR passes. Include docs-only PRs in required outcomes.
- [x] **C5 · P0 · after C4** Inspect actual remote capabilities and permissions. Configure authorized squash settings and merged branch cleanup. Verify by reading settings and PR outcomes. Record unavailable protections and manual responsibilities.
- [ ] **C5 · plan exception** When available and authorized, enforce `main` rules for PRs, required checks, current base, resolved conversations, linear squash history, no direct or force pushes and no deletion. Keep mandatory independent approvals at zero while solo. Verify rules and PR outcomes again.

**Exit.** Clean checkout and CI are green, enforcement is verified or exceptions are explicitly recorded for maintainer resolution. Never mark unavailable rules enforced.

## Phase 3 · Account integrity and architecture

Work in order from A1 through A5. Include the relevant security checks in each change and link the evidence in the [phase record](phase-3.md). Keep PRs focused. A2 can span several PRs.

- [x] **A1 · P0** Start every signup as a passenger. Keep roles off client contracts. Restrict admin access changes to server operators and separate support from self-service. Verify public, owner and admin fields through HTTP and cache-hit tests. [Evidence and PR state](phase-3.md) · [ADR 0003](adr/0003-account-access.md)
- [x] **A2 · P0 · after A1** Secure browser sessions and authentication. Start with committed PostgreSQL tests. Complete all three checks below.
  - [x] **A2.1 · Session lifecycle.** Use independent transactions to observe rotation, reuse, logout and revocation after success and rejection. Exercise simultaneous refresh, password changes and resets, suspension, and operator grants and revocations. Prove a refresh cannot create two usable successors and revoked access stays revoked. Unify password and OAuth token issuance.
  - [x] **A2.2 · Browser requests.** Define and enforce CSRF protection for cookie-based state changes, including authentication forms. Verify legitimate requests succeed and requests missing required proof or from disallowed origins leave state unchanged. Test CORS, trusted proxy handling, cookie flags, paths, expiry and clearing in development and production configurations.
  - [x] **A2.3 · Abuse and outages.** Document rate limits and Redis failure behavior for sign-in, registration and recovery. Test limits, recovery and dependency outages, including how the server identifies clients behind trusted proxies.
- [x] **A3 · P1** Decide delivery guarantees in an ADR. Verify no mail after rollback, recovery from backend and worker interruption, retry limits, dead lettering and replay with synthetic mail. Test token expiry, single use and safe replay. Minimize sensitive job data, bound retention and verify tokens stay out of logs.
- [x] **A4 · P1** Introduce enforceable module boundaries, typed errors, versioned API contracts, migration conventions and architecture tests. Migrate one capability as an example. Test server-side input validation, parameterized queries, allowlisted dynamic choices and safe errors. Keep request data out of shell commands. Record remaining exceptions.
- [x] **A5 · P1 · after A1–A2** Align provider UI, session refresh and profile contracts. Remove unused dependencies after verification. Establish component tests and a Playwright sign-in journey covering failure, accessibility, CSRF and concurrent refresh. Verify safe rendering of untrusted text and URLs, a Content Security Policy and other browser security headers.

**Complete · 2026-12-31.** A1–A5 are on main through [#10](https://github.com/4d3m2/RideConnect/pull/10) and [#13](https://github.com/4d3m2/RideConnect/pull/13). [Integration evidence](phase-3.md#integration--2026-12-31) confirms maintainer review, the squash and passing CI on main at `1169d33`. No known account blockers remain. Phase 3.5 is next in a separate chat.

**Before release.** Triage the [214 inherited dependency findings](phase-3.md#local-verification). Verify separate operator and runtime database permissions, privileged account MFA and recovery controls. Keep the [first-publication rule](adr/0003-account-access.md) for R2 and R5. Request a driving license only on attempted publication and persist driver access alongside passenger access in the same successful transaction. Define a safe reissue flow for expired pending signups and review mail retention during prolonged worker downtime.

**Exit.** A1–A5 have verified evidence and no known unresolved account release blockers. The account example, browser checks and failure tests provide a template for ride features. Stop here and hand off to Phase 3.5 in a new chat.

## Phase 3.5 · Security review

**Required after Phase 3 and before Phase 4.** Review the integrated application on current main. Use [OWASP ASVS 5.0.0](https://owasp.org/www-project-application-security-verification-standard/) as the reference, with Level 2 as the production target. Reuse Phase 3 evidence, verify it still applies and close gaps with focused changes. Use isolated services, synthetic data and no real delivery.

- [x] **S1 · P0** Record the reviewed revision, scope, trust boundaries and applicable ASVS requirements in a dated Phase 3.5 record. For each requirement record the versioned ID, status, evidence or reason it does not apply, and any follow-up. Distinguish unverified controls from confirmed defects.
- [x] **S2 · P0** Verify authentication, authorization, ownership, recovery, session invalidation, CSRF and abuse controls across API and browser flows. Include server-only admin grants, privileged MFA, recovery and auditability.
- [x] **S3 · P0** Verify XSS prevention, safe URL handling, browser headers, SQL parameter binding, command execution boundaries and database least privilege. Check isolation between the web process, migration owner and server operator.
- [x] **S4 · P0** Review sensitive data in responses, caches, queues, errors and logs. Check secret handling, build artifacts and dependency advisories, including inherited findings. Record decisions and remediation for each material risk.
- [x] **S5 · P0** Fix release blockers, add automated regression coverage and rerun applicable checks on the integrated revision. Link evidence and document residual risks, including any controls that require a deployment environment.

**Local verification · 2026-12-31.** The [review record](phase-3.5.md) covers S1–S5 on main `1169d33` plus local fixes through `41b97f5`. Checkboxes track local engineering evidence. **Evidence reviewed.** The maintainer reviewed the documents and authorized [PR #14](https://github.com/4d3m2/RideConnect/pull/14). Exit criteria are satisfied on the candidate. Integration is pending. Verify the latest PR diff, hosted checks and resulting main before proceeding.

**Production backlog.** Track the [ASVS matrix](phase-3.5-asvs.md) and [remaining risks](phase-3.5.md#residual-risks-for-maintainer-review). Address general MFA, device management, common and breached password screening, cookie prefixes, idle policy, pending signup reissue, worker downtime and audit coverage. Redact duplicate field values from Hibernate JDBC diagnostics and test log capture for [registration races](phase-3.5.md#registration-follow-up) before release. Verify the [V5 operator procedure](../../LOCAL_DEVELOPMENT.md#administrator-access), network and certificate controls, monitoring, retention and deployment artifacts. Reassess the [mitigated JJWT advisory](phase-3.5-dependencies.md) within seven days and at dependency changes.

**Exit.** S1–S5 are verified, no known security release blockers remain, and the maintainer has reviewed the evidence and outstanding risks. Track deployment-only checks explicitly for production readiness. A green CI run alone cannot establish ASVS conformance. Stop before Phase 4.

## Phase 4 · Recover the ride features

**Entry.** Confirm the [Phase 3.5 security review](#phase-35--security-review) has met its exit criteria before R1. Apply the [Definition of Done](../../CONTRIBUTING.md#definition-of-done) throughout this and subsequent phases.

- [ ] **R1 · P0** Resolve the [product decisions](phase-0.md#decisions-still-needed). Write a transition table, permission matrix and acceptance examples. Decide exact money, time, vehicle capacity, cancellation and rebooking semantics.
- [ ] **R2 · P1 · after R1** Port profile and trip behavior in separate PRs. Add forward migrations, owner-only edits, lifecycle rules, capacity constraints, public driver summaries and versioned APIs. Prove existing V1 data survives upgrade.
- [ ] **R3 · P0 · after R2** Implement scoped booking requests, decisions and cancellations with DTOs, legal transitions and database constraints. Test ownership, duplicates, self-booking, conflicting schedules, quantities and terminal states.
- [ ] **R4 · P0 · with R3** Make seat updates atomic before exposing confirmation. In repeatable PostgreSQL tests, 20 competing one-seat approvals for one remaining seat yield exactly one confirmation. Repeated cancellation restores seats once. Race acceptance against cancellation. Verify all committed counts.
- [ ] **R5 · P1 · after R2–R4** Port trip UI and booking journeys. Test two browser contexts, filtered pagination, confirmed cancellation, stale availability and denied access. Ensure list requests stay bounded as driver count grows.

**Exit.** Demonstrate feature parity against the prototype and agreed improvements on the integrated branch. Document remaining differences. Preserve the historical prototype.

## Phase 5 · Full Compose environment

- [ ] **D1 · P1 · after C3 and R5** Build non-root multi-stage images. Configure proxy, private service networking, health checks, resource limits, secrets and graceful shutdown. Verify a documented fresh start, restart, persistence and teardown with disposable volumes.
- [ ] **D2 · P1 · after D1** Run browser journeys through the proxy. Scan images, test migration failure and document backup, restore and rollback without deleting developer data.
- [ ] **D3 · P1 · after D2** Make Compose the single documented entry point for the full local stack. Verify the API and UI start without host Maven or npm after initial configuration. Check live reload, debugging, signing key setup, mail modes and OAuth redirects before retiring the [Phase 2 launcher](../../scripts/dev.mjs). Remove obsolete root scripts, duplicate configuration, stale tests, CI steps and setup instructions. Retain a host workflow only for a demonstrated development need and document why.

**Exit.** A new developer can launch a complete isolated stack with one documented Compose command after setup and reproduce the checks from tracked examples.

## Phase 6 · Production readiness

- [ ] **O1 · P0** Review threat model, data minimization, retention, abuse controls and redaction. Establish metrics, tracing where useful, correlation IDs, actionable alerts and incident ownership. Simulate representative failures.
- [ ] **O2 · P0 · after O1** Set measurable availability, latency, recovery and load targets. Run load, outage and restore drills. Record results against targets and close blockers.
- [ ] **O3 · P0 · after O2** Promote immutable versioned artifacts into staging. Verify release notes, migration compatibility, smoke checks, rollback and explicit production authorization. Record the go/no-go decision.

**Exit.** The maintainer has release evidence, a recovery runbook and no outstanding release blockers. Deployment is a separate action.

## Phase 7 · Product iterations

- [ ] **F1 · P2** Prioritize advanced search, ride history, reviews, notifications, moderation and driver verification using product evidence. Consider messaging and payments only after explicit scope decisions. Select one bounded feature per follow-up session, with the same PR and testing standards.
