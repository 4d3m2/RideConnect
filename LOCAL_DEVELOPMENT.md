# RideConnect local guide

Verified on 22 December 2026 with Java 21, the Maven wrapper, Node 22 and npm. This guide describes the original workstation and the snapshots below. Check your current branch and working tree before switching. Start at the repository root unless a section specifies another directory. Save this guide in your editor before switching to a branch that predates it.

| Branch | What you can run | Current limitation |
| --- | --- | --- |
| `master` at `a8d2773` | Auth, profiles, trip creation and browsing, booking requests, driver decisions and passenger cancellation | The local PostgreSQL database lacks `trips` and `booking`. Use H2 for a disposable demo. |
| `main` at `27a78f6` | Auth and accounts with PostgreSQL, Flyway, Redis caching, rate limits, an email queue and token cleanup | No trip or booking code. Four frontend TypeScript errors block the production build. |

## Install and verify the hooks

On the Phase 1 branch or a branch containing its changes, use Git, a POSIX shell, Node 22.22.1 or newer in the 22.x line and npm. The tested versions were Node 22.24.0 and npm 12.2.3. Use JDK 21 for backend work. From a fresh checkout at the root run the following.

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

Run these from the root. Future CI can use the same full checks after both installs, with `HUSKY=0 npm ci` at the root to skip hook registration. Pass the PR title as data via a quoted environment variable.

| Command | Coverage |
| --- | --- |
| `printf '%s\n' "$PR_TITLE" \| npm run check:message` | One commit header or proposed squash title |
| `npm run check:frontend` | Pre-push ESLint and TSX formatting for frontend changes |
| `npm run check:backend` | Pre-push Maven Spotless check for backend changes, without starting Spring |
| `npm run test:hooks` | Temporary local Git repository, synthetic commits and simulated push input, no remote |

To reproduce a staged failure, inspect `git diff --cached` and rerun `npm run check:staged` locally. For a push failure, rerun the named project command above. Fix the affected files and stage only intended hunks. If a hook is interrupted, inspect `git status` and `git stash list` for a lint-staged backup before modifying the index.

Until C1, the backend context test requires ignored settings. Only Spotless is a shared backend gate. Until C2, four strict TypeScript errors block the production build on the integration base. Keep the manual commands below for investigation. Do not copy workstation secrets into CI.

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

## Run main with the existing database

Stop the dev servers before changing branches. Use `clean` after switching so old compiled classes and migrations cannot carry over. Skip `git switch main` if you are developing on a branch based on `main`. **The default worker can send real email.** For a local check without delivery, replace the last command with the worker-disabled command below.

```sh
git switch main
docker start postgres redis
docker exec postgres pg_isready
docker exec redis redis-cli ping
cd backend
./mvnw clean spring-boot:run
```

Start Next.js in terminal 2 as above. The API uses `localhost:8080` and the UI uses `localhost:3000`. A signed-out `curl -i http://localhost:8080/api/v1/users` should return HTTP 401. Only Google OAuth is configured in the checked-in YAML.

To run without processing mail or scheduled token cleanup, use this command in `backend`.

```sh
./mvnw clean spring-boot:run \
  -Dspring-boot.run.arguments="--app.email-queue.worker.enabled=false --app.cleanup.refresh-token-cron=- --app.cleanup.password-reset-token-cron=-"
```

## Docker recovery

Both applications run on the host. The standalone containers can stay on separate networks because Spring connects through published ports. There is no Compose file. PostgreSQL 16 uses `postgres_data` and database `rideconnect_db` on port 5432. Redis 7 uses `redisdata` on port 6379. The similarly named `redis_data` volume is detached.

If the existing Redis container reports `network app-dev-network not found` again, recreate just the missing network. Its loopback default keeps the passwordless Redis port local.

```sh
docker network create --driver bridge \
  --opt com.docker.network.bridge.host_binding_ipv4=127.0.0.1 app-dev-network
docker start redis
docker port redis
docker exec redis redis-cli ping
```

Expect `127.0.0.1:6379` and `PONG`. No volume deletion or database reset is needed.

## Checks and formatting

| Working directory | Command | Purpose |
| --- | --- | --- |
| `backend` | `./mvnw spotless:check` | Check Java formatting |
| `backend` | `./mvnw spotless:apply` | Rewrite Java formatting |
| `backend` on `master` | `./mvnw test -Dredirect_uri=http://localhost:3000/oauth2/callback` | Run tests with the local redirect override |
| `backend` on `main` | `./mvnw test -Dapp.email-queue.worker.enabled=false` | Run tests with the email worker off |
| `frontend` | `npm run lint` | Check ESLint rules |
| `frontend` | `npx tsc --noEmit` | Check TypeScript |
| `frontend` | `npm run format:check` | Check TSX formatting on branches with Phase 1 |
| `frontend` | `npm run format` and `npm run lint:fix` | Rewrite formatting and apply lint fixes |
| `frontend` | `npm run build` then `npm start` | Build and serve the production UI |

If Mockito cannot attach to the JVM in a restricted environment, append `-DargLine="-javaagent:$HOME/.m2/repository/org/mockito/mockito-core/5.20.0/mockito-core-5.20.0.jar"` to the Maven test command. This path matches the dependency installed here.

See the [current handoff](docs/engineering/HANDOFF.md) for the next task and the [audit](docs/engineering/phase-0.md) for baseline results.
