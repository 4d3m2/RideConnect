# Phase 0 · Engineering assessment

**22 December 2026 · Reviewed locally.** The original assessment recommended keeping the account infrastructure on `main` and recovering ride journeys from `master`. [ADR 0008](adr/0008-ride-rebuild.md) supersedes the porting plan. The first impediment to CI was a fresh checkout that could not run the backend context test. The first release blockers concerned account permissions, privacy and booking integrity.

## Evidence and limits

The local snapshots share `b1546d0`. `main` at `27a78f6` has seven unique commits and `master` at `a8d2773` has eight. The tips differ in 87 files. Local tracking refs matched both tips. No remote settings were inspected or changed. This is a code and reproducibility review, with no production data tests, real email delivery, provider login, load testing or external dependency scan.

| Check | main | master |
| --- | --- | --- |
| Java 21, Spotless | 96 files clean | 86 files clean |
| Maven tests without ignored files | 81 passed, 1 context error | 64 passed, 1 context error |
| Maven tests with temporary local fixtures | 82 passed | 65 passed |
| ESLint and Prettier on TSX | Pass | Pass |
| Strict TypeScript | 4 errors | Pass |
| Next production build, earlier local check | Blocked by TypeScript | Pass |

**Method.** Exported each ref with `git archive` to separate empty directories. Used cached Maven artifacts, the wrapper, `./mvnw -o spotless:check test` and the explicit Mockito agent from the [local guide](../../LOCAL_DEVELOPMENT.md). Both errors came from the missing classpath import in `application.yml:6`. Repeated with temporary test-only properties, H2, synthetic credentials, local dummy service addresses, `-Dapp.email-queue.worker.enabled=false` and `-Dredirect_uri=http://localhost:3000/oauth2/callback`. Temporary fixtures are excluded from the deliverable. JavaScript checks used Node 22 and the same installed dependencies for both identical lockfiles. `npm ci --dry-run --ignore-scripts --offline` checked the frontend lock on `main`. No fresh package install was attempted.

**Earlier local verification.** The existing PostgreSQL 16 database validated against `main` at Flyway V1. Redis answered PING. With temporary H2 accounts on `master`, registration, verification, login, trip creation, request, acceptance and cancellation succeeded over HTTP. Available seats followed 2 → 1 → 2. This exercised a sequential API path. Browser behavior and competing approvals remain unverified.

## What to keep

- **main** has a useful application/service split, persistence adapters, DTOs, centralized errors, a versioned auth API, cookie sessions, an admin cleanup endpoint, rate limits, Redis caching, an email worker and token cleanup. Keep its Boot-managed security dependencies, Java 21 alignment and existing V1 migration. Its auth, user and supporting service tests provide regression examples.
- **master** demonstrates the driver and passenger journeys. Use the profile layout, forms, trip list, details and booking decisions as examples when reviewing new designs. Preserve the demo as a historical reference.
- **Both** use strict TypeScript, shared UI primitives, a cookie-aware Axios client with a shared refresh promise and Spring validation. Retain these conventions while testing failure behavior.

## Findings and technical debt

References below use paths under [the Java root](../../backend/src/main/java/com/example/RideConnect) or [the frontend source](../../frontend/src). Unless marked `master` they refer to the reviewed `main` commit. IDs refer to the [backlog](ROADMAP.md). Observed implementation gaps are distinguished from outcomes still requiring tests.

### Builds and delivery

| Work | Evidence | Consequence |
| --- | --- | --- |
| G1–G2 | `.husky/pre-commit` runs Maven tests and then entire-tree `format` and `lint:fix`. Root package only installs Husky. No tracked message hook, PR template or workflows. | Unrelated changes can be rewritten. Expensive checks depend on private settings. Replace with staged checks and test partial staging. |
| C1 | Both branches require an ignored file under `src/main/resources`. `application-test.yml` sets `spring.flyway.enable` and nests the mail worker under `spring`, while the worker reads `app.email-queue.worker.enabled`. | The test log actually applied V1 to H2 before Hibernate schema creation. The worker override is misplaced. Private resources can enter artifacts. Separate test fixtures, local credentials and production configuration. |
| C2 | `app/dashboard/page.tsx:117,160` passes nullable photo and date. `components/auth/OAuthCallbackHandler.tsx:18` calls a missing helper. `lib/auth/context.tsx:176` and `lib/types/auth.ts:122` disagree on the reset return value. | Lint passes while type checking and the build fail. Port only the matching corrections. Keep the dashboard redirect until trips exist. |
| C3–C4 | Eight Mockito service test classes plus one context test on `main`. No frontend test script. `UserServiceCacheTest` calls a mocked service dependency without exercising the Spring cache proxy. | No proof of Redis serialization, migration compatibility, HTTP policy or transaction isolation. Measure coverage before setting thresholds. |

### Account and infrastructure behavior

- **A1 · Access and privacy.** `SecurityConfig:59–72` permits both registration and user creation. `RegisterRequestDto`, `AuthService:834` and `UserMapper:37` carry request roles into users. `User.validate` checks role-specific fields. A public-role allowlist is missing from these paths. `UserController:46–50` and `UserService.findOne` use a shared response cached by ID. `UserMapper:51–75` includes national ID, address, contact details, license and salary. Split public summaries, self-service and admin operations. Review whether each field needs collection at all. Enforce field-level rules before caching and on updates.
- **A2 · Session consistency.** `AuthService.refresh:308–441` updates revocations and throws an unchecked exception on some failure paths inside a transaction. Verify committed results in a separate transaction. Existing mock verification cannot establish rollback behavior. Token issuance is duplicated in `OAuth2SuccessHandler`. Define behavior for simultaneous refresh, logout, account suspension and password changes. Review cookie settings, CSRF policy and trusted proxy handling together before deployment. Both rate-limited controller methods choose `failClosed=false`. Document the intended outage policy.
- **A3 · Email reliability.** `AuthService:122,635` enqueues during database transactions. `RedisEmailQueue.enqueue` logs certain failures and `poll` removes work before completion. `EmailService:53,77` catches delivery failures, while `EmailQueueWorker.process` retries only propagated failures. This can mark failed mail processed. Prove commit-to-delivery recovery, bounded retries, duplicate handling and safe expiry of tokens in queued and dead-letter payloads. Consider a transactional outbox with an explicit acknowledgement policy.
- **A4 · Dependency boundaries.** `application/port/EmailQueuePort` imports an infrastructure job. Application services import API exceptions, JWT implementation types and a mapper from infrastructure. Define module-owned contracts incrementally. Move policy into domain methods and enforce new boundaries with ArchUnit. Remove stale explanatory comments when behavior changes.
- **A5 · Frontend contracts.** `OAuthButtons.tsx` offers GitHub while only Google has a checked-in registration. `lib/api/client.ts:86–131` retries most 401s, including credential requests. Test failed login, session expiry and concurrent requests. `next-auth`, React Query and Zustand are listed without source imports. Review unused packages and reconcile legacy `.eslintrc.json` with the flat config. `app/layout.tsx` fetches Google fonts at build time. Decide whether to bundle them for offline builds.

### Prototype recovery

Compare the [original requirements](../../backend/src/main/java/com/example/RideConnect/docs/requirement_specifications.md), especially sections 4.2–4.5, 5 and 12. These are design inputs. Resolve conflicts before locking the schema.

| Work | Evidence on master | Required direction |
| --- | --- | --- |
| R1–R2 | `TripService.update:89–115` assigns the caller as owner and accepts availability and status. `Trip` stores float price and local times. Deletion is physical. | Keep the owner stable, authorize edits, enforce lifecycle and capacity, define currency and time, preserve history. Resolve draft/active versus scheduled/ongoing and vehicle capacity. |
| R3 | `BookingController:14–43` returns entities on unversioned routes. List, lookup and delete lack participant scoping. `BookingRepository` extends JPA directly. | Use scoped queries, minimal DTOs and typed errors. Replace direct deletion with lifecycle operations. Keep the principal as the identity source. |
| R3–R4 | `BookingService:24–135` injects the repository twice. Acceptance checks only confirmed status and remaining seats. Decline is unconditional after owner verification. Pending requests have no quantity. No migration, unique booking constraint, version or lock covers the two writes. | Define legal transitions, duplicate and self-booking policy, schedule conflicts and multi-seat rules. Serialize seat and booking state changes in one transaction. Cover conflicting decisions and retries on PostgreSQL. |
| R5 | `app/(app)/trips/page.tsx` fetches all bookings then a user per driver. `trips/[id]/page.tsx` repeats loading logic and offers cancellation only for pending requests. | Provide paginated, audience-specific results with driver summaries. Restore confirmed cancellation in the UI. Verify the complete browser journey. |

## Decisions still needed

- During [R1](phase-4.md#questions-for-r1), reconcile single versus multiple seats, rebooking after cancellation, trip and booking state names, schedule overlap, trip cancellation and visibility rules. Preserve the requirement that pending requests do not reserve seats. Monetary penalties remain conceptual.
- Before integrating real services, confirm data retention, permitted profile fields, OAuth providers and the email delivery guarantee. Document each consequential choice.
- Before release, define deployment target, service objectives, backup recovery targets and measurable performance budgets with the maintainer.

No release readiness claim follows from test counts. The backlog identifies what evidence is still needed.
