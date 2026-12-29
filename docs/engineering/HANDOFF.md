# Current handoff · Phase 3 account integrity

**Updated 2026-12-29.** Read [AGENTS.md](../../AGENTS.md), [contribution rules](../../CONTRIBUTING.md), [Phase 3 evidence](phase-3.md) and [the roadmap](ROADMAP.md#phase-3--account-integrity-and-architecture).

- [PR #9](https://github.com/4d3m2/RideConnect/pull/9) was squash merged at `58e74f0` with the same tree. [Main CI passed](https://github.com/4d3m2/RideConnect/actions/runs/51186810565). Preserve local master at `a8d2773`.
- A1 is verified locally and published in [PR #10](https://github.com/4d3m2/RideConnect/pull/10) from `fix/account-audiences` against that main base. The PR is open. Review the [access decision](adr/0003-account-access.md) and [server procedure](../../LOCAL_DEVELOPMENT.md#administrator-access). No release or hosted changes beyond publishing the branch and opening the PR.
- The maintainer wants passenger-only signup, no visible or editable roles, server-only admin grants and a license prompt on first publication. The prompt and account rule await the trip flow. The app is undeployed. Keep private settings, real delivery and existing volumes out of testing.

**Next action.** Check latest PR state, review feedback and all four CI jobs under the [manual safeguards](phase-2.md#c5-and-manual-enforcement). Obtain explicit merge approval. Verify the squash tree and green main push before branching from current main for A2.

## Resume prompt

> Resume RideConnect Phase 3 only. Read AGENTS.md, docs/engineering/HANDOFF.md, CONTRIBUTING.md and docs/engineering/phase-3.md. Verify PR #10 and CI. Preserve master at a8d2773. After A1 integration, start A2 with committed PostgreSQL session rotation and revocation tests, including simultaneous refresh, password and server grant changes. Use isolated tests without private settings or real delivery. Ask before publishing, merging or changing hosted settings.
