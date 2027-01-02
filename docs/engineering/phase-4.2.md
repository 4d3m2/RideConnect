# Phase 4.2 · Trip foundation

**2027-01-02 · Local branch `feat/trip-foundation` from `main` at `5e4ca81`.** GitHub confirmed [PR #17](https://github.com/4d3m2/RideConnect/pull/17) merged and [main push CI 41](https://github.com/4d3m2/RideConnect/actions/runs/53292066077) passed on that squash. Local main, origin/main and GitHub main matched. `git diff --exit-code 417fda4 main` confirmed the same tree as the R1 branch. Reviewed the [Phase 3.5 exit](phase-3.5.md#test-integration-and-local-cleanup) and [R1 decisions](phase-4.1.md). Local master remains at `a8d2773`. No push or PR for 4.2.

## Scope and evidence

- The [trip package](../../backend/src/main/java/com/example/RideConnect/trip/) models [R1 capacity and pricing](ride-rules.md#what-a-passenger-requests). Total seats include the driver. Only confirmed quantities reduce the offer. Parse decimal text before conversion, keep whole millimes, check multiplication and present three fractional digits. [Offer tests](../../backend/src/test/java/com/example/RideConnect/trip/TripOfferTest.java) cover A3, including the 7,999.992 TND maximum and denied inputs.
- [Schedule tests](../../backend/src/test/java/com/example/RideConnect/trip/TripScheduleTest.java) cover A4 arithmetic. Resolve dated Africa/Tunis minutes to instants, reject gaps, overlaps and conflicting offsets, and compare both journey orders at the 30-minute boundary. Publication must recheck time under lock in 4.3.
- [RideAccounts](../../backend/src/main/java/com/example/RideConnect/account/rides/RideAccounts.java) requires a caller transaction. Lock before reading the account elsewhere in that transaction. Only an eligibility category crosses the boundary. An active, verified, complete passenger or driver qualifies. Admin alone grants nothing. A license on file survives even without the driver role. The [account rule tests](../../backend/src/test/java/com/example/RideConnect/application/service/UserServiceEdgeCaseTest.java) cover missing, invalid and existing licenses. There is no independent grant operation.
- [ArchitectureTest](../../backend/src/test/java/com/example/RideConnect/ArchitectureTest.java) checks compiled dependencies. The trip types are package-private. Trips cannot use account entities, repositories, web frameworks or JDBC. [InfrastructureIT](../../backend/src/test/java/com/example/RideConnect/InfrastructureIT.java) checks eligibility without promotion, lock retention on a second connection, release at commit, suspension and denial of trip reads and updates to web and operator roles.
- [TripMigrationIT](../../backend/src/test/java/com/example/RideConnect/TripMigrationIT.java) uses synthetic rows on disposable PostgreSQL 16. It covers fresh creation, populated V1 with and without Flyway history and populated V5 from main. It compares account and role rows, session fields and prior history including checksums, then checks the V1 baseline marker, V5 grant survival, validation and zero repeat migrations. Attempts to transfer ownership or store fractional seats or millimes fail without changing the row.

## Rollout and recovery

Apply [V6](../../backend/src/main/resources/db/migration/V6__trip_foundation.sql) as migration owner. It creates an empty trips table, an index on owner and departure, and a trigger that prevents changes to trip ID and owner. Schedule the foreign key creation when a brief lock on users is acceptable. No account backfill, migration edits or new runtime privileges. The schema permits incomplete drafts and requires complete published terms. PostgreSQL checks whole numeric values before any integer rounding. Storage bounds are 100 characters per locality and vehicle field, 255 per private landmark and 200 for the optional public description. Keep vehicle and landmark data out of logs.

Validate Flyway before enabling writers. On failure inspect lock contention and schema drift. Leave applied history intact and correct forward. For application rollback retain V6 and run the earlier account application with migrations managed separately. No user data or existing volumes were used for verification.

## Local checks

- `cd backend && ./mvnw -B -ntp clean spotless:check verify` passed on JDK 21 after formatting the lock test. All 105 unit and 51 integration tests passed with zero skips. `docker compose --env-file .env.example config --quiet` and `bash scripts/ci/check-package.sh` passed. `jar tf backend/target/backend-*.jar` listed V1 through V6.
- `git diff --exit-code main -- 'backend/src/main/resources/db/migration/V[1-5]*' backend/src/main/resources/application.yml` passed. MarkdownIt checked 295 relative links and anchors across 38 Markdown files. `git diff --check main` and `printf '%s\n' 'feat(trips): model trip terms and driver eligibility' | npm run check:message` passed. Hosted CI is pending publication.

## Remaining work

Follow [ADR 0009](adr/0009-ride-transactions.md) in 4.3. Define the locality allowlist, apply text and strict input checks before persistence, grant only necessary trip rights and test session, ownership, account changes, rollback, deactivation and time transitions together. A1 and A2 still require command tests. Discovery, booking concurrency and browser cases remain on the [roadmap](ROADMAP.md#phase-4--design-and-build-the-ride-marketplace). Keep the [production security backlog](ROADMAP.md#phase-35--security-review), especially database diagnostic redaction. No HTTP, frontend or booking changes here.

Next action is maintainer authorization for push and PR. Leave review and merge to the maintainer. Stop before 4.3.
