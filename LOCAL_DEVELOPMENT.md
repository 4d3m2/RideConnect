# RideConnect local guide

Verified on 22 December 2026 with Java 21, the Maven wrapper, Node 22 and npm. This guide describes the original workstation and the snapshots below. Check your current branch and working tree before switching. Start at the repository root unless a section specifies another directory. Save this guide in your editor before switching to a branch that predates it.

| Branch | What you can run | Current limitation |
| --- | --- | --- |
| `master` at `a8d2773` | Auth, profiles, trip creation and browsing, booking requests, driver decisions and passenger cancellation | The local PostgreSQL database lacks `trips` and `booking`. Use H2 for a disposable demo. |
| `main` at `27a78f6` | Auth and accounts with PostgreSQL, Flyway, Redis caching, rate limits, an email queue and token cleanup | No trip or booking code. Four frontend TypeScript errors block the production build. |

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
| Root | `npm ci` | Install Husky hooks on a fresh clone. The pre-commit hook runs backend checks and rewrites frontend files. |
| `backend` | `./mvnw spotless:check` | Check Java formatting |
| `backend` | `./mvnw spotless:apply` | Rewrite Java formatting |
| `backend` on `master` | `./mvnw test -Dredirect_uri=http://localhost:3000/oauth2/callback` | Run tests with the local redirect override |
| `backend` on `main` | `./mvnw test -Dapp.email-queue.worker.enabled=false` | Run tests with the email worker off |
| `frontend` | `npm run lint` | Check ESLint rules |
| `frontend` | `npx tsc --noEmit` | Check TypeScript |
| `frontend` | `npx prettier --check "src/**/*.tsx"` | Check TSX formatting |
| `frontend` | `npm run format` and `npm run lint:fix` | Rewrite formatting and apply lint fixes |
| `frontend` | `npm run build` then `npm start` | Build and serve the production UI |

If Mockito cannot attach to the JVM in a restricted environment, append `-DargLine="-javaagent:$HOME/.m2/repository/org/mockito/mockito-core/5.20.0/mockito-core-5.20.0.jar"` to the Maven test command. This path matches the dependency installed here.

See the [current handoff](docs/engineering/HANDOFF.md) for the next task and the [audit](docs/engineering/phase-0.md) for baseline results.
