# Current handoff · Phase 3 account integrity

**2026-12-29.** Read [AGENTS.md](../../AGENTS.md), [contribution rules](../../CONTRIBUTING.md), [Phase 3 evidence](phase-3.md) and the [roadmap](ROADMAP.md#phase-3--account-integrity-and-architecture).

A1 and the planning update are integrated. [PR #11](https://github.com/4d3m2/RideConnect/pull/11) was squash merged as `5587e8f` and [main CI passed](https://github.com/4d3m2/RideConnect/actions/runs/52524953869). Preserve master at `a8d2773`. Follow the [manual safeguards](phase-2.md#c5-and-manual-enforcement).

A2–A5 are local on `fix/session-rotation` from that main. Six ordered commits await maintainer review. No publication, new PR or hosted run. Start with A2.1 (`b2c6142`). Prepare one focused PR at a time from current main. Recheck the base and CI after each approved merge.

Review the [test results and rollout](phase-3.md#a5--2026-12-29), including V3/V4, the independent mail key, coordinated API and client changes, and inherited dependency findings. Release checks remain open. Phase 3.5 has not started.

## Resume prompt

> Resume RideConnect Phase 3 integration only. Read AGENTS.md, HANDOFF.md, CONTRIBUTING.md, phase-3.md and the Phase 3 roadmap. Verify main and the local commits on fix/session-rotation. Preserve master at a8d2773. Start with A2.1 review. Use disposable infrastructure and synthetic data, no private settings or real email. Ask before publishing, merging or changing hosted settings. Keep the records current. Stop before a separate Phase 3.5 session, required before Phase 4.
