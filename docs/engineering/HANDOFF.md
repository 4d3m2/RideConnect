# Current handoff · Phase 3 account integrity

**Updated 2026-12-29.** Read [AGENTS.md](../../AGENTS.md), [contribution rules](../../CONTRIBUTING.md), [Phase 3 evidence](phase-3.md) and the [Phase 3 roadmap](ROADMAP.md#phase-3--account-integrity-and-architecture).

- **A1 is integrated.** [PR #10](https://github.com/4d3m2/RideConnect/pull/10) was squash merged as `3140e2c`. The tree matched and [main CI passed](https://github.com/4d3m2/RideConnect/actions/runs/52518733501). Preserve local `master` at `a8d2773`.
- **Planning update.** [PR #11](https://github.com/4d3m2/RideConnect/pull/11) carries the roadmap from `docs/security-roadmap` based on `3140e2c`. Check its integration and latest main CI before branching. Follow the [manual safeguards](phase-2.md#c5-and-manual-enforcement).
- **Sequence.** Include security checks in A2 through A5. Finish Phase 3, then hand off to a separate [Phase 3.5 security review](ROADMAP.md#phase-35--security-review) before any Phase 4 work. Apply the Definition of Done in every phase.
- **Preserve [ADR 0003](adr/0003-account-access.md).** Signup is passenger-only. Keep roles off client contracts and admin grants server-only. Keep the [grant maintenance window](../../LOCAL_DEVELOPMENT.md#administrator-access) until A2 verifies concurrent issuance. The first-publication license prompt awaits the trip flow.

**Next action.** Start A2.1. Read committed session state from independent transactions after successful and rejected refreshes. Cover simultaneous refresh, password changes and resets, logout, suspension and operator access changes. Then complete A2.2 browser protections and A2.3 rate limits and outage behavior. The app is undeployed. Keep existing volumes and Flyway migrations intact.

## Resume prompt

> Resume RideConnect Phase 3 only. Read AGENTS.md, docs/engineering/HANDOFF.md, CONTRIBUTING.md, docs/engineering/phase-3.md and the Phase 3 roadmap. Verify Git, PR #11 and main CI. Preserve master at a8d2773. Once the roadmap is on main and CI is green, branch from current main. Start A2.1 with isolated PostgreSQL tests for session rotation and revocation, including concurrent refresh, password changes and admin grants or revocations. Continue A2–A5 in order with security checks in each PR. Use synthetic data, no private settings or real delivery. Ask before publishing, merging or changing hosted settings. Update the handoff and stop before Phase 3.5.
