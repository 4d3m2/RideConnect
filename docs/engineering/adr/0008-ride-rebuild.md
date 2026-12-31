# ADR 0008 · Build trips and bookings from scratch on main

**Accepted by the maintainer on 2026-12-31.** Amends the ride delivery direction in [ADR 0001](0001-delivery.md). Retains the [modular monolith](0002-architecture.md), [account rules](0003-account-access.md) and [capability boundaries](0006-capability-boundaries.md).

## Decision

Build new trip and booking modules, migrations, API contracts and frontend flows from current `main`. Keep the existing account system, Spring Boot application, PostgreSQL database, Redis infrastructure, Next.js client and shared UI controls. Extend the current profile where the ride journeys need it.

Preserve local `master` at `a8d2773` as a read-only reference. Use [git show](../../../LOCAL_DEVELOPMENT.md#inspect-the-ride-prototype) to identify journeys and useful presentation ideas such as the trip card and status badge. Write new implementations against the agreed contracts. Do not merge or cherry-pick prototype code, import its schema or reproduce its authorization and data access patterns.

## Evidence and alternatives

The [prototype assessment](../phase-0.md#prototype-recovery) and the comparison against `main` at `e73bd50` show why a direct port would be unsafe.

| Prototype behavior | Required design |
| --- | --- |
| Trip updates assign the caller as owner and accept client-supplied availability and status. | Check ownership on the server. Derive availability from capacity and confirmed seats. Enforce transitions in domain methods. |
| Declining a confirmed booking can strand a seat. Competing approvals can read the same availability. | Coordinate trip and booking writes in one transaction. Verify legal transitions, retries and races against PostgreSQL. |
| Booking endpoints return entities. The UI loads all bookings and fetches a profile per driver. | Scope reads to the caller and select explicit response fields. Return public driver summaries with bounded search results. |

Refactoring the prototype in place would replace its data model, permission checks, transactions and client contracts together. Main has no ride tables or published ride API to migrate. Starting fresh lets us test each capability incrementally. Replacing the entire application would also discard working account, session and migration protections.

## Consequences

The [Phase 4 plan](../ROADMAP.md#phase-4--design-and-build-the-ride-marketplace) starts with product decisions. The maintainer and implementer must resolve the open rules in R1. Examples from the prototype inform acceptance tests. Record intentional differences so useful journeys are retained without inheriting defects.

Use the existing account publication rule through an account API. Request a missing license only at publication and preserve an existing one. A failed or abandoned first publication must leave the account unchanged. Keep pending requests outside allocated capacity. Require the R4 concurrency evidence before enabling confirmation.

This decision changes no deployed behavior or data. Future migrations must preserve applied checksums and account data. Document rollout and recovery with each change.
