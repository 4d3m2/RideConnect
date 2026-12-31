# Working on RideConnect

This repository is the memory shared by the solo maintainer and successive AI sessions. Work on **one phase per chat**. A phase can contain several small PRs. If interrupted, resume the same phase from its first incomplete item.

## Start here

1. Read [the current handoff](docs/engineering/HANDOFF.md) and [contribution rules](CONTRIBUTING.md). Read only the relevant phase in [the backlog](docs/engineering/ROADMAP.md) and the linked decisions for the change. Earlier chat history is optional.
2. Check `git status --short --branch`, `git log -3 --oneline` and `git branch -vv`. Confirm the actual branch, changes and base against the handoff. Preserve unrelated work. Check PR or CI state when relevant. Report differences and update stale assumptions before continuing.
3. State the phase, acceptance criteria and first action. Respect the maintainer's latest instructions. Stay within the agreed phase even when a later fix looks easy. Record newly found work in the backlog.

## While working

- Use `main` as the integration base. Use short-lived branches and PRs per [ADR 0001](docs/engineering/adr/0001-delivery.md). Build trips and bookings from scratch under [ADR 0008](docs/engineering/adr/0008-ride-rebuild.md). Preserve local `master` at `a8d2773`. Inspect it with `git show master:<path>` for journey and visual reference only. Never merge or cherry-pick the prototype.
- Keep the [modular monolith](docs/engineering/adr/0002-architecture.md). Match the surrounding code and add focused tests. Prefer small, reversible changes.
- Apply the [security checks in the Definition of Done](CONTRIBUTING.md#definition-of-done) in every phase. Verify the [Phase 3.5 exit evidence](docs/engineering/phase-3.5.md#test-integration-and-local-cleanup) before Phase 4 and carry forward the [production backlog](docs/engineering/ROADMAP.md#phase-35--security-review). Start Phase 4 with R1 product decisions before implementation.
- Use the [local guide](LOCAL_DEVELOPMENT.md) for commands. Keep secrets, personal data, generated artifacts and raw logs out of commits and handoffs. Use synthetic fixtures and disposable infrastructure. Preserve existing database volumes and the Flyway baseline.
- Check authorization before publishing, merging, changing remote settings or doing destructive work. A local change, a pushed branch, an open PR and a merged PR are distinct states.

## Close the session

Update the current handoff as part of the work. Leave a short dated phase record under `docs/engineering/` with the decisions, evidence and outstanding risks. Update backlog status only when acceptance criteria are verified. Include branch and base, PR state, exact checks and results, unresolved items, and the next action. Keep the current handoff short by linking to records. Check links, review `git diff --check` and inspect the final working tree. Finish with a copyable next-session prompt and stop before the next phase.
