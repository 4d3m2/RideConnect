# Phase 3.5 · Security review · 2026-12-31

**Evidence reviewed · PR #14 merged.** S1–S5 engineering checks passed on the candidate. The maintainer reviewed the documents and reported no concerns. See [integration and review findings](#integration-and-review-findings) for the verified squash and test follow-up. Stop before Phase 4. This is a scoped review, with no ASVS conformance or production readiness claim.

## S1 · Revision and scope

At intake, `git status --short --branch`, `git log -3 --oneline` and `git branch -vv` showed clean unpublished `docs/phase-3-integration` at `86d3d51`. Local main, origin/main and `gh api repos/4d3m2/RideConnect/branches` agreed on `1169d33`. GitHub listed only main. `gh pr view 13` and `gh run view 52726546539` confirmed [#13](https://github.com/4d3m2/RideConnect/pull/13) merged and [all four main jobs passed](https://github.com/4d3m2/RideConnect/actions/runs/52726546539). PR head `9ea4100` and squash have the same tree. The connector returned 404, so verification used the CLI.

Local `fix/phase-35-security` starts at that main. `2eae48e` carries over the unpublished docs. `4b4daa0` updates dependencies and token parsing. **Reviewed candidate `41b97f5`** preceded the [registration follow-up](#registration-follow-up) in `891f509`. See [publication](#publication) for the initial PR. Local master remains `a8d2773`.

[ASVS 5.0.0 matrix](phase-3.5-asvs.md) covers all 253 Level 1 and 2 IDs in the [official CSV](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/docs_en/OWASP_Application_Security_Verification_Standard_5.0.0_en.csv). There are 94 evidence rows, 76 inapplicable, 45 incompletely verified, 33 deployment checks and five known target gaps. These are dispositions, not a score. The production target is Level 2. Reviewed the integrated account surface and [Phase 3 evidence](phase-3.md#integration--2026-12-31). Prototype rides, deployed infrastructure, live providers, third-party internals and production data were outside scope.

Treat browsers, account IDs, profile fields, OAuth returns, cookies and forwarding headers as untrusted. Next serves the UI. Spring enforces the decision at each API boundary. PostgreSQL owns grants, sessions, account state and leased jobs. Redis holds disposable summaries and counters. A named operator, migration owner, web process, mail worker, TLS issuer, Google and SMTP relay each have distinct responsibilities. The worker shares the application's mail key. The web process retains substantial account-data rights. Compromise of either process requires incident response.

## S2 · Identity and access

- [ADR 0007](adr/0007-privileged-access.md) closes the ordinary-session admin path and inbox-only privileged recovery. [InfrastructureIT](../../backend/src/test/java/com/example/RideConnect/InfrastructureIT.java) verified direct TLS with and without the enrolled certificate, a mismatched grant, stale sessions, rejected writes without target changes, server-only promotion and operator attribution. [SessionIT](../../backend/src/test/java/com/example/RideConnect/SessionIT.java) verified denied recovery while granted, recovery after revoke and competing issuance.
- Rotation formerly extended the session indefinitely. Every device now has a seven-day server deadline by default. Multiple devices are permitted without a count limit. Logout ends one family. Replay, password change, reset, suspension and grant changes end all. The effective idle ceiling equals the remaining family lifetime. Google logout and RideConnect logout are independent. Renewed provider authentication can establish another ordinary session. No elevated assurance is inferred.
- Registration previously disclosed duplicate CIN or email. Password login disclosed a provider. Aligned public responses and password work, retained verification after correct credentials and added cross-IP login and per-account password-change budgets. Timing equality is unproven. The [authentication contract](../../backend/src/main/java/com/example/RideConnect/docs/AUTH.md#authentication-throttling) records limits. Account budgets can delay legitimate sign-in. Redis outage denies throttled operations. BrowserIT and SecureBrowserIT verified denial before mutations and correct cookies. GoogleLoginIT used H2 and a loopback provider. No real Google or SMTP requests.
- Password policy changed for new writes. Long Unicode inputs, legacy bcrypt verification and current-password checks are covered. The [Playwright tests](../../frontend/e2e/sign-in.spec.ts) covered duplicate signup with one committed job, successful and rejected repeated reset with unchanged final password, keyboard sign-in, denied logout without write proof, two-tab single rotation, logout and zero active sessions. The recovery proof was seeded. Delivery was disabled.

## S3 · Browser, execution and database

- BrowserJourney checked escaped markup, rejected unsafe avatar, CSP nonce changes, framing, referrer and MIME headers. React and fixed Thymeleaf templates render text. Only the allowlisted avatar origin is used. Keep the unused chart style helper isolated from untrusted configuration. Inline styles remain allowed.
- JdbcDirectoryStore switches between fixed ordering expressions and binds page values. JPA and outbox SQL use parameters. InfrastructureIT rejected malformed and duplicated parameters without a row-count change. ArchitectureTest checks compiled application code for process launch dependencies. Reflection and embedded library internals remain outside that check.
- [RestrictedWebIT](../../backend/src/test/java/com/example/RideConnect/RestrictedWebIT.java) verified the actual runtime login with startup migration disabled, signup, login, refresh, owner access and immediate revocation. InfrastructureIT exercised independent web and operator logins, denied direct grant changes, schema DDL and history reads, denied operator password reads and recorded session_user. Only the operator can execute the grant function among those roles. V1–V4 are unchanged. Clean creation and populated V2 upgrade through V5 passed. Prior grants require new enrollment.

## S4 · Data and dependencies

- [Response allowlists](../../backend/src/main/java/com/example/RideConnect/docs/users.md) separate public, owner and administrative fields. Keep identity numbers, contacts, birth dates and license information restricted. Redis stores only public profile projections for five minutes and digested rate identifiers with bounded windows. Treat digests as guessable. Restrict cache and backup access.
- Password encodings, proof digests, session IDs and signing keys are confidential. Require independent access, refresh and mail keys. RuntimeSettings rejects short and reused keys. JwtService accepts only bounded signed tokens. The outbox stores job metadata and account IDs. [MailOutboxIT](../../backend/src/test/java/com/example/RideConnect/MailOutboxIT.java) checked leases, expiry, single use, replay and captured logs. Workers purge expired rows when polling. During downtime monitor and purge separately. Reissue pending signups only after verifying ownership and invalidating earlier proofs. No self-service resend yet.
- Application logs include pseudonymous UUIDs, route and event information. Grant history records the database login. Privileged checks log allow or deny, actor, route and method. Scheduler and cleanup failures now log type only. Removed credential lookup and expired token identifiers from debug logs. Captured tests cover synthetic exception text. Review proxy, ORM, provider and database diagnostics independently. Prevent credential, query, body and proof logging. Restrict access and retention.
- [Dependency decisions and baseline inventory](phase-3.5-dependencies.md) cover all 215 current baseline pairs, 214 removed, zero new and one mitigated JJWT finding. Recheck before each release. No scanner exceptions. The JAR excludes private and test settings. The isolated Next build contained no synthetic server-secret marker or private configuration files.

## S5 · Reproduction and decision

Java 21.0.13.1, Node 22.24.0, disposable PostgreSQL 16 and Redis 7, synthetic identities, loopback services and no private environment files. Maven and frontend jobs inherited only HOME, PATH and named test inputs. Run Maven and browser jobs sequentially because both compile into the same test directory.

| Check | Result |
| --- | --- |
| In backend, `./mvnw -o -B -ntp clean spotless:apply spotless:check verify` | Passed 78 unit/context and 40 integration tests, no skips |
| `bash scripts/ci/check-package.sh` | Passed resource exclusions and refusal to start without credentials |
| In isolated frontend, `npm ci --ignore-scripts --no-audit`, `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm run test:coverage`, `NEXT_TELEMETRY_DISABLED=1 npm run build` | Passed, 22 tests. Searched .next for synthetic build marker and private filenames |
| `PLAYWRIGHT_EXECUTABLE_PATH=/usr/bin/brave bash scripts/ci/browser.sh` with temporary BROWSER_CAPTURE | Passed two journeys and database assertions. Four synthetic screenshots outside Git |
| `npm audit --json` in each isolated project and `bash scripts/ci/check-dependencies.sh origin/main` | Both npm audits clean, OSV comparison passed |
| `npm run test:dev`, `npm run test:hooks`, actionlint, staged checks and Commitlint | Passed |
| `gitleaks git --redact --log-opts="origin/main..HEAD" .`, local Markdown links, versioned ID coverage and `git diff --check main...HEAD` | Passed locally |

Early runs exposed an empty test trust store, an obsolete mock, formatting, concurrent compilation and a test login override. Corrected the fixtures and reran the full checks in order. The security decision applies to this local combination only. Review the full diff against main, pass hosted checks and verify the resulting main revision after any separately authorized integration.

### Residual risks for maintainer review

**Before production**, assign the [matrix](phase-3.5-asvs.md) follow-ups. Known Level 2 gaps are unprefixed cookies, missing common and breached password screening, ordinary single-factor login and lack of a user device list with remote logout. Prefer a coordinated cookie migration. Use an approved offline screening source. Privileged access already requires a second factor. All sessions are revoked on credential change. Verify shorter idle policy, aggregate load controls for hashing, directory traffic and OAuth, provider state denial, mail retention and pending-signup recovery. The fixed session cap and existing rate limits reduce exposure during development.

**Deployment gates** include [individual operator MFA and recovery](../../LOCAL_DEVELOPMENT.md#administrator-access), trust and revocation management, real role inheritance and network ACLs, UTC and synchronized clocks, edge TLS, HTTPS-only API access, forwarding, headers on errors and static assets, private origins, vault provisioning, backup protection, SMTP identity and delivery, redacted durable audit logs, alerting and incident drills. Benchmark password work under bounded ingress concurrency. Recheck SBOM and the outstanding advisory. Carry forward [V3/V4 constraints](phase-3.md#integration-and-recovery) and apply the [V5 rollout](adr/0007-privileged-access.md#compatibility-and-recovery). Keep old writers offline and roll forward.

## Publication

On 2026-12-31 the maintainer reported reading the review documents at `0d0aa39`, raised no concerns and authorized a push and PR. This satisfies the evidence review in the [Phase 3.5 exit criteria](ROADMAP.md#phase-35--security-review) on the tested candidate. The remaining integration steps include full diff review, resolution of feedback, green checks and separate merge authorization. Reopen the review if new blockers emerge.

`git ls-remote --heads origin` and `gh run list --branch main --limit 1` reconfirmed main at `1169d33` and successful CI. Commitlint passed for the PR title and incoming range. The normal push passed Spotless, ESLint and Prettier. `gh pr create` and `gh pr view fix/phase-35-security` confirmed [PR #14](https://github.com/4d3m2/RideConnect/pull/14) open against main at initial head `0d0aa39`. This documentation follow-up records publication. Verify checks against the latest head before integration. No merge or settings change.

## Registration follow-up

**2026-12-31.** Local on `fix/phase-35-security` from PR #14 head `d2ab5c6`, base `1169d33`. GitHub CLI confirmed the open PR and passing checks on that published head. Two new MailOutboxIT races failed before the fix. Both requests passed the prechecks and the losing insert failed at flush. A deferred test constraint also demonstrated a different wrapper at database commit.

AuthService now handles the result outside the registration transaction. The persistence adapter matches PostgreSQL unique violations on the two V1 users constraints by structured metadata. The existing driver is available at compile time for that lookup. Unrelated errors propagate. The account and its mail job still commit together. No migration or API change. Keep the constraint names in sync if the schema changes. The test database alone uses temporary DDL.

Java 21 with HOME and PATH only, synthetic fixtures and disposable PostgreSQL 16 and Redis 7. In backend, `./mvnw -o -B -ntp clean spotless:check verify` passed 78 unit/context and 44 integration tests. [MailOutboxIT](../../backend/src/test/java/com/example/RideConnect/MailOutboxIT.java) verified identical responses, a single account and its sole mail job after competing email, CIN and deferred email conflicts. An unrelated unique failure propagated without leaving mail. Root `bash scripts/ci/check-package.sh` passed. Hibernate diagnostics included duplicate field values in the isolated tests. [Track redaction separately](ROADMAP.md#phase-35--security-review). No raw diagnostics retained in Git.

`PLAYWRIGHT_EXECUTABLE_PATH=/usr/bin/brave bash scripts/ci/browser.sh` passed both journeys including duplicate signup and single-use recovery. Local link checks, Gitleaks and `git diff --check` passed.

## Integration and review findings

**2026-12-31.** GitHub confirmed [PR #14](https://github.com/4d3m2/RideConnect/pull/14) merged from `891f509` against `1169d33`. Local main, origin/main and hosted main agree on squash `641474e`. `git diff --exit-code 891f509 641474e` is empty. Conventions, Backend, Frontend and Scans passed on the [PR head](https://github.com/4d3m2/RideConnect/actions/runs/52944461531) and [main push](https://github.com/4d3m2/RideConnect/actions/runs/52945409908). The remote `fix/phase-35-security` branch was deleted.

Reviewed all three [findings](https://github.com/4d3m2/RideConnect/pull/14#pullrequestreview-6572747373). The [registration thread](https://github.com/4d3m2/RideConnect/pull/14#discussion_r5108011100) still shows unresolved. The merged fix handles only the email and CIN violations after rollback. MailOutboxIT covers both fields, deferred commit, a single surviving job and propagation of an unrelated violation. The thread remains for the maintainer to close.

The remaining two requests are covered by the tests from local commit `926b1b6`. [Java](../../backend/src/test/java/com/example/RideConnect/BackendApplicationTests.java) and [TypeScript](../../frontend/src/lib/auth/auth.test.tsx) reject 14 and accept 128 code points using supplementary characters that take two UTF-16 units each plus one ASCII character. [SessionIT](../../backend/src/test/java/com/example/RideConnect/SessionIT.java) holds the first reset transaction open until PostgreSQL observes the competing request blocked. The same proof with a different valid password must then fail. Only the winner's password matches the stored hash and no session remains active. No runtime, API or migration change.

Local checks with Java 21, Node 22, synthetic data and isolated settings passed after formatting corrections.

- Backend `./mvnw -o -B -ntp clean spotless:check verify` passed 79 unit/context and 45 integration tests with zero skips on disposable PostgreSQL 16 and Redis 7. Root `bash scripts/ci/check-package.sh` passed.
- Isolated frontend `npm ci --offline --ignore-scripts --no-audit`, `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm run test:coverage` (23 passed) and `NEXT_TELEMETRY_DISABLED=1 npm run build` passed. The sandboxed build stalled during compilation. A separate isolated copy built successfully outside the sandbox.
- Checked local Markdown links and `git diff --check`. Hosted results above cover the merged revision only. The [production backlog](ROADMAP.md#phase-35--security-review) still includes duplicate values in Hibernate diagnostics, observed again with synthetic inputs.

## Test integration and local cleanup

**2026-12-31.** [PR #15](https://github.com/4d3m2/RideConnect/pull/15) merged from `test/phase-35-auth` based on `641474e` into main at `e73bd50`. [Main push CI](https://github.com/4d3m2/RideConnect/actions/runs/53042660069) passed. `git diff --exit-code 31faaf2 e73bd50` confirmed identical trees.

Before deleting the two local branches, `git diff --exit-code 86d3d51 2eae48e` confirmed that `docs/phase-3-integration` matched the docs commit in PR #14. `git diff 926b1b6 e73bd50` showed only superseded status notes on `fix/phase-35-security`. `git bundle verify` passed for the local recovery copy. `git branch -vv` confirmed only main and master remain locally. Carry the production risks above into Phase 4 in a new chat.
