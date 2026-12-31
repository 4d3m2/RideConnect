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

Run the full checks with JDK 21, Node 22 and Docker running. The `test` phase alone needs no Docker. Testcontainers starts temporary PostgreSQL and Redis instances with random ports during `verify`. It fails when Docker is unavailable. Spring tests use synthetic settings on the test classpath, disable scheduled jobs and never contact SMTP. The Google callback test uses H2 and a loopback provider.

```sh
(cd backend && ./mvnw -B -ntp clean spotless:check verify)
bash scripts/ci/check-package.sh
npm run test:dev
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

After the [two installs](#install-and-verify-the-hooks), start Docker with Compose v2 and run this from the repository root on a POSIX host.

```sh
npm run dev
```

The [launcher](scripts/dev.mjs) creates a private, ignored `.env` from [the template](.env.example) on first use, generates two JWT keys and a separate mail key and preserves the file on subsequent starts. It waits for healthy PostgreSQL, Redis and Mailpit services in [Compose](compose.yaml), then starts Maven and Next.js on the host for live reload. Use `npm run dev:backend` for the services and API alone. Compose by itself starts only the three dependencies.

Open [registration](http://localhost:3000/register) after the API reports `Started BackendApplication`. Use `localhost` consistently for browser URLs and callbacks. Verify service health in another terminal.

```sh
docker compose ps
curl -i http://localhost:8080/api/v1/users
```

Expect three healthy services and HTTP 401 when signed out. Ctrl+C stops the apps. Use `docker compose down` to stop services while retaining project volumes. Leave unrelated containers and volumes alone. Loopback defaults are 15432 for PostgreSQL, 16379 for Redis, 11025 for Mailpit SMTP and 18025 for its inbox. Change occupied service ports in `.env` and restart. The launcher derives the JDBC URL and mail port. PostgreSQL initializes credentials only on a new volume.

### Mail and Google sign-in

Edit only the private root `.env` for local providers. Use one `KEY=value` per line and single quotes around values containing spaces, `#` or `$`. Restart the launcher after edits. Keep credentials and verification links out of reports, logs shared with others and source control.

- **Default local mail.** With `MAIL_MODE=mailpit`, register a synthetic user, open [Mailpit](http://127.0.0.1:18025), follow the verification link and sign in. Messages stay local.
- **Real delivery.** Choose `MAIL_MODE=smtp` and set `MAIL_HOST`, `MAIL_PORT` (typically 587), `MAIL_USERNAME` (also the sender address), `MAIL_PASSWORD` and `MAIL_FROM_NAME`. Use credentials accepted by your authenticated STARTTLS provider. Startup checks connectivity and authentication. Only a registration or reset confirms inbox delivery. The two modes use separate PostgreSQL outbox channels, so switching to SMTP cannot deliver queued Mailpit messages. Pending SMTP work can resume on the next SMTP start.
- **Google.** Set both `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` for a web application. Register `http://localhost:8080/login/oauth2/code/google` as the authorized redirect URI. Spring redirects successful logins to `http://localhost:3000/oauth2/callback`. Use an account distinct from a password registration. The app rejects automatic linking. Leave both settings empty to hide the button and disable the provider locally. A partial pair fails startup.

For an older local file, add an independent random `MAIL_TOKEN_SECRET` (at least 32 bytes) and see [mail recovery](docs/engineering/adr/0005-mail-delivery.md). Then keep a private backup and compare it to the new template. Add `MAIL_MODE` and `MAILPIT_SMTP_PORT`, remove placeholder Google credentials and retain the existing database credentials. Let the launcher generate a fresh file if you need new signing keys. Rotating keys invalidates existing sessions.

### How Spring gets its settings

[application.yml](backend/src/main/resources/application.yml) resolves placeholders such as `${MAIL_PASSWORD}` from Spring configuration sources. The launcher parses `.env` and supplies the API's process environment. It passes only a public Google visibility flag to Next.js alongside ordinary host settings. The frontend defaults to `http://localhost:8080`. Never put secrets in `NEXT_PUBLIC_*`.

Bare `./mvnw spring-boot:run` does not load the root `.env`. A missing `MAIL_HOST` can surface as a `MailSenderAutoConfiguration` error. Check the deepest cause. Use the root launcher locally. The old classpath `secrets.properties` is excluded from builds.

For deployment supply separate runtime variables or an external Spring configuration. Provide `SPRING_DATASOURCE_URL`, database username and password, `REDIS_HOST`, port and password, both JWT keys, MAIL_TOKEN_SECRET, SMTP and Google settings, `FRONTEND_URL` and `REDIRECT_URI` as referenced in the YAML. The launcher, local profile, generated file and example credentials are for development only. Keep tests isolated from all private settings and real delivery.

## Administrator access

All signups start as passengers. There is no default administrator. V5 closes all earlier grants. [ADR 0007](docs/engineering/adr/0007-privileged-access.md) explains rollout and rollback constraints. Ordinary loopback HTTP development cannot use privileged endpoints.

### Review and deployment

1. Stop old writers. Use a dedicated non-superuser owner to migrate through V5. Preserve V1 and all historical assignments for private review. Create distinct unprivileged login roles for the web process and each named operator. Deny inherited or public schema creation, role administration, migration ownership and membership across these roles. Restrict connections and require MFA for console access. Verify the database and effective rights before enabling access.
2. As migration owner run the following with the site's actual role names. The [permissions script](scripts/admin/database-access.sql) assumes fresh roles. Audit existing grants independently. Only the owner should administer the schema. The web process can read grants and operate on application data. Each operator can invoke the local approval function. Protect both identities. A compromised runtime can still read or modify account data.

```sh
psql -X -v web=ride_web -v operator=individual_login -f scripts/admin/database-access.sql
```

3. Supply the web login and set `SPRING_FLYWAY_ENABLED=false`. Use UTC on database and application hosts. Configure the API TLS connector with a protected server key, a dedicated client trust store and `SERVER_SSL_CLIENT_AUTH=want`. Require end-to-end TLS to that connector for privileged access. Verify issuer policy, expiry, revocation, rejection of untrusted peers and direct ingress restrictions. Never translate a proxy header into a client certificate.
4. Independently verify the active local account holder, UUID, email verification and completed profile. Issue a unique client authentication certificate with hardware-protected key custody separate from the password. Verify its leaf SHA-256 fingerprint through the issuing authority. Use 64 lowercase hexadecimal digits without separators. Never request passwords or private keys.

### Grant, revoke and recover

From the database host with an individual operator login over a protected local socket or loopback, select the database through protected client settings. Check the connection before running the [script](scripts/admin/admin-access.sql).

```sh
psql -X -c 'select current_database(), session_user, inet_client_addr()'
psql -X -f scripts/admin/admin-access.sql
```

Enter the UUID and exactly `GRANT` or `REVOKE`. Only grants prompt for the verified fingerprint. Unknown accounts, invalid actions, duplicate live grants, reused active fingerprints and missing grants on revoke fail. Revocation works on inactive accounts. Both actions terminate sessions and invalidate unused reset links. Sign in again. Check for 403 without the enrolled certificate and approved access only with it. Review the grant times and individual logins privately as an authorized auditor.

```sql
SELECT user_id, granted_at, granted_by, revoked_at, revoked_by
FROM admin_grants ORDER BY granted_at DESC;
```

Forgotten password, missing key or suspected compromise requires immediate revocation. Revoke the certificate at the issuer too. A live grant prevents ordinary mail recovery. Independently repeat the original identity checks, investigate access records, recover the ordinary account and rotate credentials before considering a fresh approval with a new certificate. Never grant based solely on inbox access. Log the decision outside the web database and review denied attempts. Test operator lockout recovery and retained audit records before deployment.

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

## Browser journey

From the root with Docker, JDK 21 and Node 22 available, run `bash scripts/ci/browser.sh`. The script copies frontend sources and build inputs to a temporary directory, installs locked dependencies, and downloads Playwright Chromium unless you set PLAYWRIGHT_EXECUTABLE_PATH to an installed Chromium-compatible browser. For example, `PLAYWRIGHT_EXECUTABLE_PATH=/usr/bin/brave bash scripts/ci/browser.sh`.

Leave 127.0.0.1 port 3310 free. The test uses synthetic credentials, a random API port, fresh PostgreSQL and Redis containers and a production Next.js build. It never starts the mail worker. A separate Maven invocation selects BrowserJourney to keep the normal backend suite independent of Node. The browser also submits a duplicate signup and redeems a seeded synthetic recovery proof twice. It checks sign-in errors, keyboard access, response headers, denied writes, two-tab session restoration and logout. CI runs this after the backend coverage upload. Do not point browser tests at deployed services.

For review screenshots, set `BROWSER_CAPTURE` to an absolute temporary directory outside Git. Successful browser checks on PRs save synthetic login, dashboard, registration and recovery images in the `browser-review` Actions artifact for seven days. Keep the browser fixture synthetic and exclude logs and session data.
