# Current handoff · Phase 1 next

**Updated 2026-12-22.** Phase 0 assessment is complete locally. Next session covers **Phase 1 only**, starting with G1. Read [AGENTS.md](../../AGENTS.md), [CONTRIBUTING.md](../../CONTRIBUTING.md) and the [Phase 1 checklist](ROADMAP.md#phase-1-local-workflow-and-repository-conventions). Open the [audit](phase-0.md) only as needed.

## Starting state

- Local documentation branch `docs/phase-0-audit` based on `main` at `27a78f6`. `master` at `a8d2773` holds the ride prototype. Neither tip was moved in Phase 0. No publishing, PR, merge or remote settings change in this session.
- Verify with `git status -sb`, `git branch -vv`, `git log -3 --oneline` and `git diff --stat main...HEAD`. If this phase has since merged, start the next branch from current `main`. If still local, preserve the docs branch and arrange its PR before integration. You can inspect tooling and validate hooks in a disposable fixture while it is pending. Never reset a branch to the hashes above.
- Decisions agreed on [delivery](adr/0001-delivery.md) and [architecture](adr/0002-architecture.md). Sole maintainer, short-lived branches, Conventional Commits, PR-only squash integration. Hooks, CI and remote enforcement are **planned**. No mandatory second reviewer while solo.
- [Local commands](../../LOCAL_DEVELOPMENT.md) depend on existing ignored files. The workstation has standalone Docker services. Phase 0 used isolated exports with synthetic settings and no real delivery. Respect existing data and keep private configuration out of artifacts.

## Evidence and open risks

- Both exports passed Spotless, ESLint and TSX formatting. The context test on each failed without the ignored properties file. With disposable settings, 82/82 tests passed on `main` and 65/65 on `master`. Strict TypeScript fails in four places on `main` and passes on `master`. [Commands and findings](phase-0.md#evidence-and-limits).
- Do not make private configuration or the four failing types mandatory prerequisites for a documentation commit. C1 and C2 must be resolved before enabling required CI. Account permissions, privacy, session persistence, email reliability and booking concurrency remain open.
- The existing pre-commit hook runs all backend tests and rewrites the frontend. Check for unrelated changes before invoking it. Keep Phase 1 separate from feature ports, application fixes, Compose and remote protection.

## Next action

Inspect `package.json`, both npm lockfiles, `frontend/package.json`, `.husky/pre-commit` and `git config --get core.hooksPath`. Establish a reproducible setup, then implement G2 and G3. Verify the exit criteria in an isolated Git fixture before updating this file.

**Prompt for the next chat**

> Start RideConnect Phase 1 only. Read AGENTS.md and docs/engineering/HANDOFF.md, verify Git state, then implement G1–G3 from the roadmap. Keep the prototype intact, verify the hooks in isolation, and leave a tested handoff for Phase 2.

## How to replace this handoff

Keep one current checkpoint. Preserve prior evidence in a dated phase report. Record the completed and remaining IDs, base and working branch, latest relevant commits or PR links, actual merge status, decisions and changed paths. Include exact commands and outcomes, exceptions, external actions still pending, first next action and a self-contained prompt. If interrupted, name the current phase and first unfinished item.
