# ADR 0001 · Integrate through short-lived PRs into main

**Accepted in Phase 0, 2026-12-22.** Phase 2 added [PR checks and a hosted protection exception](../phase-2.md#c5-and-manual-enforcement).

The two branches contain independent work. `main` carries migrations, Redis and mail integration. `master` carries prototype rides and some UI fixes. A bulk merge would couple unrelated changes and restore older configuration.

Base work on `main` and preserve `master` at `a8d2773` as a historical reference. [ADR 0008](0008-ride-rebuild.md) replaces the original plan to port ride features with a new implementation through focused, tested PRs. Use the [contribution workflow](../../../CONTRIBUTING.md) for all changes, including governance. Keep the history linear through squash merges. Avoid a permanent `develop` branch.

The solo maintainer reviews the diff without a mandatory second approver. Require CI checks and resolution of review conversations when configured. Revisit independent approval when another maintainer can review. Local hooks provide feedback. CI must validate the PR independently.

The initial docs and setup PRs precede automated enforcement. Record their manual checks and do not require a check on GitHub until it has run successfully. If the repository cannot support a planned protection, document exactly what remains unenforced.
