# RideConnect local guide

Use a clean checkout of the Phase 2 branch or a revision containing it. Start at the repository root unless otherwise specified. The preserved `master` prototype has separate setup requirements.

## Install and verify the hooks

Use Git, a POSIX shell, Node 22.22.1 or newer in the 22.x line and npm. The tested versions were Node 22.24.0 and npm 12.2.3. Use JDK 21 for backend work. From a fresh checkout at the root run the following.

```sh
node --version
npm --version
npm ci
git config --get core.hooksPath
npm run
npm --prefix frontend ci
npm --prefix frontend run
java -version
(cd backend && ./mvnw --version)
```

The two installs replace their own `node_modules` directories from separate lockfiles. The root installs development tools and runs `prepare` to configure Husky. Expect `.husky/_`. If hooks are missing, check that lifecycle scripts and dev dependencies are enabled, unset `HUSKY=0` and run `npm run prepare`. The frontend owns ESLint, Prettier and application dependencies. For Markdown alone, stop after the root setup. No private properties, environment files or services are needed for these checks.

- **pre-commit** runs `npm run check:staged`. Git checks the staged diff for whitespace errors and conflict markers. lint-staged hides unstaged hunks of partially staged files, checks staged frontend JavaScript and TypeScript with ESLint and checks staged `frontend/src/**/*.tsx` with Prettier. It restores hidden edits. Neither task requests fixes. Review `git diff --cached` after staging corrections.
- **commit-msg** runs `npm run check:message -- --edit "$1"` on Git's message file using the [contribution rules](CONTRIBUTING.md#preparing-a-change). A failure leaves changes staged. Correct the message and retry.
- **pre-push** checks each affected project once for outgoing branch updates. It compares the local and remote tips. For new branches it uses the merge base with `origin/main`, then local `main`, then the empty tree. Tags, branch deletions and Markdown are skipped. Fetch missing remote commits if Git cannot compare tips. Checks read the current working tree, so push the checked-out branch from a clean tree. CI must independently check the submitted revision.

## Shared validation commands

Run these from the root. CI uses `npm ci --ignore-scripts --no-audit` for each lockfile. Pass the PR title as data via a quoted environment variable.

| Command | Coverage |
| --- | --- |
| `printf '%s\n' "$PR_TITLE" \| npm run check:message` | One commit header or proposed squash title |
| `npm run check:frontend` | Pre-push ESLint and TSX formatting for frontend changes |
| `npm run check:backend` | Pre-push Maven Spotless check for backend changes, without starting Spring |
| `npm run test:hooks` | Temporary local Git repository, synthetic commits and simulated push input, no remote |

To reproduce a staged failure, inspect `git diff --cached` and rerun `npm run check:staged` locally. For a push failure, rerun the named project command above. Fix the affected files and stage only intended hunks. If a hook is interrupted, inspect `git status` and `git stash list` for a lint-staged backup before modifying the index.

Run the full checks with JDK 21, Node 22 and Docker running. The `test` phase alone needs no Docker. Testcontainers starts temporary PostgreSQL and Redis instances with random ports during `verify`. It fails when Docker is unavailable. Spring tests use synthetic settings on the test classpath, disable scheduled jobs and never contact SMTP. H2 is only for the fast suite.

```sh
(cd backend && ./mvnw -B -ntp clean spotless:check verify)
bash scripts/ci/check-package.sh
npm run check:frontend
npm --prefix frontend run typecheck
npm --prefix frontend run test:coverage
NEXT_TELEMETRY_DISABLED=1 npm --prefix frontend run build
```

The [workflow](.github/workflows/ci.yml) runs on every PR targeting main, including docs and title edits, and on pushes to main. Conventions checks the incoming range and PR title. Backend and Frontend publish JaCoCo XML and LCOV for seven days. Scans checks workflow syntax and incoming commits for secrets. OSV compares the Maven POM and both npm lockfiles against the base, prints current package/advisory pairs and blocks new ones. Review inherited advisories separately. Reproduce on Linux x86-64 with full Git history and `jq` installed.

```sh
tools=$(mktemp -d)
bash scripts/ci/install-scanners.sh "$tools"
export PATH="$tools:$PATH"
actionlint
gitleaks git --redact --log-opts="origin/main..HEAD" .
bash scripts/ci/check-dependencies.sh origin/main
```

## Isolated development services

**If Maven fails at `MailSenderAutoConfiguration`**, look for `Could not resolve placeholder 'MAIL_HOST'` near the bottom of the exception. Phase 2 removed the automatic classpath import of `secrets.properties`. Compose reads `--env-file` for containers only. The host JVM also needs the variables in its own shell. Setting the mail host alone leaves other required variables missing. Use the complete example below or supply an external configuration. Check for `Started BackendApplication` because DevTools can report Maven build success after application startup fails.

[Compose](compose.yaml) uses project-scoped volumes and loopback ports 15432 (PostgreSQL), 16379 (Redis), 11025 (SMTP) and 18025 ([Mailpit](http://127.0.0.1:18025)). Use a shell without runtime overrides. Change ports in a private copy of [.env.example](.env.example) if occupied. Keep the JDBC URL in sync with the database port. Use the same file for Compose and the API. From the repository root run the following.

```sh
docker compose --env-file .env.example up -d --wait
docker compose --env-file .env.example ps
(
  set -a
  . ./.env.example
  set +a
  cd backend
  ./mvnw clean spring-boot:run \
    -Dspring-boot.run.arguments="--app.email-queue.worker.enabled=false --app.cleanup.refresh-token-cron=- --app.cleanup.password-reset-token-cron=-"
)
```

If you are already in `backend/`, the equivalent local startup is below. The subshell exports the example values for this run only. The tracked example disables the email worker and both cleanup jobs.

```sh
docker compose -f ../compose.yaml --env-file ../.env.example up -d --wait &&
  (set -a && . ../.env.example && set +a && ./mvnw spring-boot:run)
```

Start the UI in a second terminal with `npm --prefix frontend run dev`. The example uses synthetic credentials, placeholder Google registration and a local mail sink. A signed-out `curl -i http://127.0.0.1:8080/api/v1/users` should return 401. After stopping the API, run `docker compose --env-file .env.example down` to retain the project volumes. Leave existing standalone containers and volumes alone.

For other environments, supply variables directly or set `SPRING_CONFIG_ADDITIONAL_LOCATION=file:/absolute/path/to/runtime.properties` outside the checkout. Use uppercase datasource keys from the example. Hibernate validates after Flyway. The old classpath file is ignored and excluded from release builds. Clean before switching branches. Never deploy synthetic credentials, disable SMTP authentication outside local development or point tests at a persistent database.

## Preview trips on master

The original workstation has ignored files `backend/src/main/resources/secrets.properties` and `frontend/.env`. Keep them private. Spring requires the properties file even for the test profile. The frontend uses `NEXT_PUBLIC_API_URL=http://localhost:8080` and `NEXT_PUBLIC_OAUTH_URL=http://localhost:8080`.

In terminal 1, run the API with the in-memory test database. The redirect override handles a case mismatch between `redirect_uri` in the YAML and `REDIRECT_URI` in the local properties file.

```sh
git switch master
cd backend
./mvnw clean spring-boot:run \
  -Dspring-boot.run.useTestClasspath=true \
  -Dspring-boot.run.profiles=test \
  -Dspring-boot.run.arguments="--app.oauth2.redirect-uri=http://localhost:3000/oauth2/callback --server.address=127.0.0.1"
```

In terminal 2, start Next.js. Run `npm ci` inside `frontend` first for a fresh installation.

```sh
cd frontend
npm run dev
```

Open [registration](http://localhost:3000/register). Use dummy details and open the verification link printed beside `EMAIL_VERIFICATION_STUB` in terminal 1. Register a driver and a passenger in separate browser profiles. Create a trip at [/trips/create](http://localhost:3000/trips/create), request a seat from [/trips](http://localhost:3000/trips), then accept as the driver and cancel as the passenger. Stop both processes with Ctrl+C. H2 discards the demo data when the API stops.

## Checks and formatting

| Working directory | Command | Purpose |
| --- | --- | --- |
| `backend` | `./mvnw spotless:check` | Check Java formatting |
| `backend` | `./mvnw spotless:apply` | Rewrite Java formatting |
| `backend` on `master` | `./mvnw test -Dredirect_uri=http://localhost:3000/oauth2/callback` | Run tests with the local redirect override |
| `backend` on Phase 2 | `./mvnw clean test` | Run the isolated suite |
| `frontend` | `npm run lint` | Check ESLint rules |
| `frontend` | `npx tsc --noEmit` | Check TypeScript |
| `frontend` | `npm run format:check` | Check TSX formatting on branches with Phase 1 |
| `frontend` | `npm run format` and `npm run lint:fix` | Rewrite formatting and apply lint fixes |
| `frontend` | `npm run build` then `npm start` | Build and serve the production UI |

See the [current handoff](docs/engineering/HANDOFF.md) for the next task and the [audit](docs/engineering/phase-0.md) for baseline results.
