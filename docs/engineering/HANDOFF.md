# Current handoff · Phase 2 startup and backend follow-up

**Updated 2026-12-22.** Read [AGENTS.md](../../AGENTS.md), [contribution rules](../../CONTRIBUTING.md), the [Phase 2 record](phase-2.md) and [backlog](ROADMAP.md). Phase 3 has not started.

- [PR #8](https://github.com/4d3m2/RideConnect/pull/8) was squash merged at `41fb62d`. Its green PR and failing main push had identical trees. The push failed on a premature Redis eviction assertion. [PR #9](https://github.com/4d3m2/RideConnect/pull/9) is open from `fix/phase-2-backend` against that base. The [follow-up record](phase-2.md#integration-and-backend-follow-up--2026-12-22) covers the 100-cycle check, failure probe and Maven startup verification.
- The [local startup follow-up](phase-2.md#local-startup-follow-up--2026-12-22) in PR #9 adds `npm run dev` and `npm run dev:backend`. Use the ignored root `.env` for local development only. Mailpit is the fresh-install default. Real SMTP can deliver mail when selected. Tests must stay isolated. The maintainer confirmed external inbox delivery and Google sign-in. [Phase 5 D3](ROADMAP.md#phase-5--full-compose-environment) tracks cleanup of the root launcher once Compose covers the development workflow.
- C5 has a [documented exception](phase-2.md#c5-and-manual-enforcement). GitHub read-back confirmed squash-only PR merges, PR titles as squash defaults and automatic merged-branch cleanup. The current private plan cannot enforce PRs or checks. OSV blocks new advisories and reports inherited findings for separate triage.
- Preserve local `master` at `a8d2773`. The remote does not advertise it. Use [isolated settings](../../LOCAL_DEVELOPMENT.md#isolated-development-services), keep credentials external and leave existing volumes and V1 alone.

**Next action.** The maintainer should review PR #9, confirm the four latest green checks and current base, resolve conversations and squash merge with the checked title. Confirm the squash tree and a passing push run on updated main before branching for Phase 3.

## Prompt after integration

> Start RideConnect Phase 3 only. Read AGENTS.md, docs/engineering/HANDOFF.md and CONTRIBUTING.md. Verify Git and PR state, confirm PR #9 was squash merged on updated main and check the resulting push run. If integration or green CI is pending, stop before Phase 3. Preserve master at a8d2773. Branch from current main and follow only the Phase 3 roadmap in order. Use isolated tests without private settings or real delivery. Follow the manual safeguards in the Phase 2 record. Ask before publishing, merging or changing hosted settings. Verify acceptance criteria and update the roadmap, phase record and handoff.
