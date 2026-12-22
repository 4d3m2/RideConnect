# Phase 1 · Local workflow and repository conventions

**2026-12-22 · G1–G3 verified locally.** The maintainer squash merged Phase 0 in [PR #6](https://github.com/4d3m2/RideConnect/pull/6). Phase 1 branch `chore/phase-1-workflow` is now based on `main` at `9cb526a`. The maintainer will push and open the Phase 1 PR. No CI or remote settings changed.

## Decisions and files

- G1 moved lint-staged out of the frontend. Root `package.json` and `package-lock.json` pin the hook tools. The corresponding frontend files keep app tooling separate and expose a read-only TSX check.
- G2 replaced the full tests and rewrites in [pre-commit](../../.husky/pre-commit) with staged whitespace, [ESLint and Prettier checks](../../lint-staged.config.mjs). [Commit-msg](../../.husky/commit-msg) uses [Commitlint](../../commitlint.config.mjs) with required scope. [Pre-push](../../.husky/pre-push) selects projects from outgoing branch updates. The [fixture](../../scripts/test-hooks.sh) never needs a remote.
- G3 added [issue](../../.github/ISSUE_TEMPLATE/change.md) and [PR](../../.github/pull_request_template.md) templates. [README](../../README.md), [contribution rules](../../CONTRIBUTING.md) and [local guide](../../LOCAL_DEVELOPMENT.md#shared-validation-commands) cover setup, shared checks, review and reproduction. Updated the [backlog](ROADMAP.md) and [handoff](HANDOFF.md).

## Evidence

1. Before PR #6, `git status --short --branch`, `git log -3 --oneline`, `git branch -vv`, `git diff --stat main...HEAD` and `git merge-base main HEAD` confirmed the clean starting branch `docs/phase-0-audit` at `ce1b7b4` over `main` at `27a78f6`. Phase 1 was initially committed as `1d9e474`.
2. `java -version`, `(cd backend && ./mvnw --version)`, `node --version`, `npm --version` and `git --version` reported OpenJDK 21.0.13.1, Maven 3.9.14, Node 22.24.0, npm 12.2.3 and Git 2.98.0. Inspected `npm run` and `npm --prefix frontend run`. In a temporary Git repository with both manifest pairs, `npm ci --offline --no-audit --no-fund` and `npm --prefix frontend ci --offline --no-audit --no-fund` passed from cache. `git config --get core.hooksPath` returned `.husky/_`. npm reported deprecations and blocked install scripts for sharp and unrs-resolver. No script approvals were added.
3. `npm run test:hooks` passed with clean installs. A scoped docs commit and docs-only push check passed with root tools alone. Missing scope and unknown type failed. Two backend updates plus a deletion requested one Spotless invocation using a stand-in. Git blob comparisons proved partial staging and unrelated edits survived success and failure. ESLint blocked explicit `any`. A deliberately broken fixture commit failed the installed pre-push hook with `@typescript-eslint/no-explicit-any`. An early sandbox run hid nested Node output. A separate run outside the sandbox confirmed the staged lint diagnostic.
4. Overlaid the changed manifests and hook files on `git archive HEAD backend frontend` in the temporary repository. With no properties or env file, `MAVEN_ARGS=-o npm run check:backend` passed Spotless on 96 Java files. `npm run check:frontend` passed ESLint and TSX formatting. After creating a fixture branch changing both projects, the following simulated update passed both checks and `git diff --exit-code` stayed clean.

```sh
printf 'HEAD %s refs/heads/test/affected %040d\n' "$(git rev-parse HEAD)" 0 |
  MAVEN_ARGS=-o .husky/_/pre-push origin unused
```

5. `printf '%s\n' 'chore(repo): validate commits and staged changes' | npm run check:message` passed. Ran `sh -n` on the three hooks and fixture, `node --check` on both configs, local Markdown link checks and `git diff --check`.

## After the Phase 0 squash

- `git ls-remote origin refs/heads/main refs/heads/master refs/heads/docs/phase-0-audit refs/heads/chore/phase-1-workflow refs/pull/6/head` returned `main` at `9cb526a` and the PR head at `ce1b7b4`. Both trees matched. Local `master` and cached `origin/master` still point to `a8d2773`. The remote did not advertise `master`.
- `git rebase --onto main ce1b7b4 chore/phase-1-workflow` replayed only Phase 1 without conflicts. `git range-diff ce1b7b4..1d9e474 main..7a6ffb6` showed an identical patch. `git diff --exit-code 1d9e474 7a6ffb6` confirmed identical trees before the documentation refresh.
- Repeated both offline installs, `npm run test:hooks`, `MAVEN_ARGS=-o npm run check:backend` and `npm run check:frontend` in a new Git repository from `git archive 7a6ffb6`. All passed without private files, including all 96 Java files. `git log -1 --format=%s 7a6ffb6 | npm run check:message` passed for the proposed squash title.

## Limits and next action

Hook checks use the current checkout and can be bypassed. Independent CI remains pending. The context test needs C1 and strict typing and the production build need C2. These were not rerun. See [baseline evidence](phase-0.md#evidence-and-limits). Preserve the prototype and confirm its backup before cleanup. After the maintainer squash merges Phase 1 and updates local `main`, verify the merged changes and start Phase 2 with C1.
