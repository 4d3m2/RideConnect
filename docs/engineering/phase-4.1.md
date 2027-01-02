# Phase 4.1 · Product and domain design

**2027-01-02 · R1 design review.** Local branch `docs/ride-domain-design` from `main` at `5ef0af8`. Initial review took place before publication. [PR #16](https://github.com/4d3m2/RideConnect/pull/16) merged into main. GitHub reported success for [CI run 38](https://github.com/4d3m2/RideConnect/actions/runs/53047121643) on the squash commit's push. After `git fetch origin main`, `git rev-parse main origin/main master` showed both main refs at `5ef0af8` and the local prototype at `a8d2773`. The base was clean before drafting R1.

Reviewed the [Phase 3.5 exit record](phase-3.5.md#test-integration-and-local-cleanup) and [outstanding production controls](ROADMAP.md#phase-35--security-review), including redaction of database errors. The [planning change](phase-4.md#planning-evidence) touched only Markdown. The [recorded journey](../../LOCAL_DEVELOPMENT.md#inspect-the-ride-prototype) supplies a comparison for acceptance. No prototype code, API changes, migrations or data changes enter R1.

## Decisions

The maintainer approved R1 locally. See the [reconciled requirements](../../backend/src/main/java/com/example/RideConnect/docs/requirement_specifications.md), [transition tables and access matrix](ride-rules.md), [ADR 0009](adr/0009-ride-transactions.md) and [23 acceptance examples](ride-acceptance.md).

- Tunisia, dated Africa/Tunis schedules and a 30-minute gap across both roles. The owner closes the trip after arrival with a 24-hour fallback.
- Vehicles seat 2–9 including the driver. The requester travels with the group. Exact TND per seat from 0.000 to 999.999. Pending groups lock terms but reserve neither seats nor time.
- One live attempt per pair. Only passenger cancellation permits rebooking. Selective driver cancellation needs an audited category. Deactivation cancels future participation.
- Guests see limited listings with short public descriptions. Protect meeting points and vehicle details. Phone sharing is optional, mutual and time-limited.
- Keep the prototype's request, approval and confirmed cancellation journey. Replace mutable ownership, client-controlled availability and unscoped booking reads. Require a PostgreSQL transaction per action and serialize both calendars and seats.

## Risks and scope

The design uses 200 characters for “short”, an approved locality list with exact matching and the existing account pagination bounds as working defaults. Review them when defining the API. Public text can leak information. A copied number cannot be recalled. Unnamed companions cannot be checked for schedule conflicts. A driver can cancel the last group and raise the price. Category records support review but cannot prevent abuse. Define retention periods, abuse response and audit access before rollout.

Carry [follow-ups](ROADMAP.md#phase-4--design-and-build-the-ride-marketplace) into delivery. No proof of attendance, license validation service, phone ownership verification, ratings submission, payments, sanctions, ride moderation, messaging or notifications in R1. No runtime rollout or data rollback. Review or revert the documents together if policy changes.

## Verification and next action

- `git diff --exit-code main origin/main` and `git diff --check main` passed. `git status --short --branch` plus `git branch -vv` confirmed the documentation branch, unchanged main and preserved master.
- Local Python checks using MarkdownIt over `git ls-files --cached --others --exclude-standard '*.md'` resolved 277 relative links and heading anchors in 37 files with zero failures. Checked whitespace and table widths across all eight changed Markdown files including new files. Counted ten trip and ten booking transitions, eleven permission rows, seven field projections and 23 unique cases. Decimal and date arithmetic confirmed the quote and overnight gap examples. Only milestone 4.1 is checked in Phase 4.
- `printf '%s\n' 'docs(rides): define trip and booking rules for phase 4' | npm run check:message` passed. Application tests, migration checks, browser tests and concurrency runs are deferred to the linked delivery milestones. Main CI covers the base only.

## Integration review

**2027-01-02.** GitHub confirmed PR #16 merged, main still at `5ef0af8` and its push CI successful. No remote `docs/ride-domain-design` branch or R1 PR at review time. `git diff --exit-code 31faaf2 e73bd50` confirmed the Phase 3.5 follow-up trees match. `git diff --name-only e73bd50 main` listed only Markdown.

Reviewed all eight files against the [account contract](../../backend/src/main/java/com/example/RideConnect/docs/users.md), ADRs and [R1 deliverables](phase-4.md#r1-deliverables). Clarified optional phone sharing at publication, edits against other commitments, the automatic closure boundary, system cancellation on deactivation and the outcomes of approval races. Checked guest, owner, requester and administrator visibility, untrusted listing and booking inputs, and exclusions for sensitive fields. These are design checks. Delivery still requires the denied-write, privacy and concurrency evidence above.

Rechecked the links, table widths, examples and proposed title above. `git diff --cached --check` and `npm run check:staged` passed for the documentation change. The local commit and pre-commit hooks passed. `git diff --check main...HEAD` and `npm run check:message -- --from main --to HEAD` passed.

The maintainer authorized the push and [PR to main](https://github.com/4d3m2/RideConnect/pulls?q=is%3Apr+head%3Adocs%2Fride-domain-design) and will review and merge after checks and conversations are clear. No further R1 product decision is pending. Verify the merge and main push CI for the squash commit in the next session, then start 4.2 from current main.
