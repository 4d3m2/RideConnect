## Scope

Link the issue or backlog ID. Describe behavior before and after, dependencies and exclusions. Include sanitized screenshots for UI changes.

## Acceptance examples and tests

- Given … when … then …
- For a failure or boundary case, given … when … then …

List the environment, synthetic setup, exact commands and results. Explain skipped checks and give steps to reproduce failures. Omit secrets, personal data and raw logs.

## Security evidence

Which permissions, untrusted inputs or sensitive data are affected? Link the relevant tests, including rejected requests and their expected effects on stored data. Record any remaining risk and follow-up. For documentation alone, describe the checks performed.

## Risks, migration and rollback

Describe security, privacy, API, performance and operational impact. Include rollout order, data migration, irreversible effects and recovery steps. Explain any items that do not apply.

## Maintainer review

- [ ] The branch targets `main`. The PR title passes Commitlint and will be the squash title.
- [ ] I reviewed the entire diff against the Definition of Done in `CONTRIBUTING.md`.
- [ ] I resolved feedback and verified applicable checks on the latest revision.
