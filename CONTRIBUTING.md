# Contributing to RideConnect

Start with [current work](docs/engineering/HANDOFF.md), [installation and checks](LOCAL_DEVELOPMENT.md#install-and-verify-the-hooks) and the [prioritized backlog](docs/engineering/ROADMAP.md). Local hooks give feedback. The [CI workflow](.github/workflows/ci.yml) checks every PR to main. See the [handoff](docs/engineering/HANDOFF.md) for hosted enforcement.

## One change per PR

1. Select a backlog item or issue. State the problem, scope, acceptance examples, dependencies and any irreversible effects. Record consequential design decisions in `docs/engineering/adr/` with status, alternatives, rationale and consequences.
2. Start with a clean, current `main`. Branch with a type and short lowercase description, for example `feat/trip-search`, `fix/session-rotation` or `docs/booking-rules`. Keep unrelated cleanup separate.
3. Use Conventional Commits for commits and the PR title. Use `type(scope): imperative summary`, for example `fix(auth): revoke expired sessions`. Choose a meaningful scope. Types are `feat`, `fix`, `refactor`, `test`, `docs`, `perf`, `build`, `ci`, `chore`, `style` and `revert`. Mark breaking changes with `!` and document impact and migration in the body.
4. Test the change, inspect the full diff and open a PR to `main`. Describe the behavior before and after, linked work, test evidence, risks and rollback. Add screenshots for UI changes and migration notes for data changes.
5. Review the diff as a maintainer. AI can assist, but the maintainer owns the decision. Resolve all conversations and pass required checks on the up-to-date branch. Squash merge through the PR using its validated title. Delete only merged feature branches. Preserve `master` as a read-only reference under [ADR 0008](docs/engineering/adr/0008-ride-rebuild.md).

## Preparing a change

Use the [issue template](.github/ISSUE_TEMPLATE/change.md) and [PR template](.github/pull_request_template.md). To reproduce a failure, include the revision, tool versions, working directory, synthetic inputs, exact command, expected behavior and observed error. Remove identifying data and credentials.

Use one scope without spaces. Start the summary with a lowercase verb, omit the trailing period and keep the header within 100 characters. For example, `feat(api)!: remove the legacy login endpoint` needs a migration explanation. Commitlint checks header syntax. The maintainer reviews the meaning, imperative wording and breaking-change notes.

Run the [shared checks](LOCAL_DEVELOPMENT.md#shared-validation-commands) before requesting integration. Verify the final PR title again if edited. The solo maintainer reviews the diff, tests and recovery plan without requiring a second approver. Use the exact checked title in the squash dialog.

## Engineering standards

**Backend.** Use Java 21 and the checked-in Maven wrapper. Keep controllers responsible for HTTP mapping, validation and principal extraction. Check authorization and ownership on the server. Express use cases and transaction boundaries in application services. Keep state transitions in domain methods, with typed errors mapped centrally. Use explicit request and audience-specific response DTOs. Keep persistence and network details behind module boundaries.

**Data and contracts.** Version APIs consistently under `/api/v1`. Document success, errors, permissions, pagination and compatibility. Keep schema changes in forward Flyway migrations. Enforce invariants with database constraints and transaction-safe writes. Use exact money types with explicit currency and documented rounding. Define time zone semantics at the API boundary. Test migrations and concurrent writes against PostgreSQL. Keep Redis data reconstructible or provide a recovery mechanism for jobs.

**Frontend.** Use strict TypeScript. Separate route composition, feature behavior, API contracts and reusable controls. Reuse the shared HTTP client and cookie session handling. Represent loading, empty, failure and success states. Test keyboard access, labels, responsive layouts and critical interactions. Client-side guards support navigation. The backend decides access.

**Privacy and operation.** Minimize sensitive fields in requests, responses, caches, telemetry and logs. Keep private configuration outside tracked files and release artifacts. Define timeouts and outage behavior for dependencies. Document recovery, compatibility and observable failure signals for operational changes.

## Definition of Done

Apply relevant items to each PR in every phase. Explain any deferred checks and link their follow-up. The [Phase 3.5 review](docs/engineering/ROADMAP.md#phase-35--security-review) uses this evidence across the integrated application.

- [ ] Acceptance examples pass, including failure paths, permissions and boundary conditions.
- [ ] Identify affected permissions, untrusted inputs and sensitive data. Record which security controls apply and how they were verified. Include a regression test for each security fix and verify denied requests cannot make unauthorized changes.
- [ ] A bug fix includes a regression test. A new rule has unit tests. Persistence, Redis, HTTP boundaries and races have appropriate integration tests. Critical user journeys have browser coverage.
- [ ] Formatting, lint, strict typing, tests and builds pass for affected areas. Document known baseline failures separately. Required CI checks pass before merge.
- [ ] API, migration, security, performance and operational impacts were reviewed. Changes have a safe rollout and recovery plan.
- [ ] No sensitive data, unrelated edits or generated files enter the diff.
- [ ] Docs, decision records and handoff reflect actual status. The maintainer has reviewed the PR and resolved feedback.

For documentation-only work, verify paths, examples, internal links and whitespace. Do not count a mocked test as evidence of database locking, browser behavior or external delivery.
