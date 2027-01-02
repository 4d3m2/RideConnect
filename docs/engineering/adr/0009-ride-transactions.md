# ADR 0009 · Coordinate trip, booking and calendar writes

**Accepted by the maintainer in R1 on 2027-01-02.** Extends [ADR 0002](0002-architecture.md), [ADR 0003](0003-account-access.md), [ADR 0006](0006-capability-boundaries.md) and [ADR 0008](0008-ride-rebuild.md). See the [product rules](../ride-rules.md) and [R1 record](../phase-4.1.md). Implementation and PostgreSQL evidence remain due in R2–R4.

## Decision

Use one application service transaction per command in the modular monolith. The account capability owns eligibility, driver access and the account coordination lock. Trips own terms, publication and the offer. Bookings own attempts and seat allocations. Coordinate through narrow public application interfaces in the same PostgreSQL transaction. Domain methods enforce transitions. Keep repositories private and check dependencies with architecture tests. No HTTP calls, mail, Redis or asynchronous jobs decide a write.

### Serialization

1. Resolve the actor from the current session. Identify immutable participants from server data with a scoped lookup. Acquire affected account locks in stable account ID order, then trip locks in stable trip ID order, then affected booking locks in stable booking ID order. Lock the owner for publication and edits, and both driver and requester for single-booking writes. Always lock by identity even for an empty calendar. Two trips do not share a trip lock.
2. Whole-trip cancellation needs the driver and trip locks, then all live attempts. It only removes commitments. It must never wait for additional account locks after locking the trip. A concurrent calendar check can conservatively fail on the still-committed trip and succeed on retry. New requests and approvals must pass the same trip lock.
3. With fresh reads after waiting, recheck session, eligibility, relationship, current terms revision, effective state, server time, available seats and relevant account calendars. A calendar check reads both driving and riding commitments under the common account lock. Include recently completed journeys for the 30-minute rule. Never trust a pre-lock snapshot, browser clock or search response.
4. Validate the entire command before committing. Backstop it with database constraints for identity, references, valid quantities, price, time order and one live attempt per pair. Serialize aggregate capacity checks under the trip lock. Return only committed results. Any failure rolls back the entire transaction, including success audit entries.

### Commit boundaries

| Command | Indivisible effects |
| --- | --- |
| Publish | Validate the private draft, owner, schedule and vehicle. Invoke the account publication rule, retaining passenger access and any existing license. Commit a missing license, driver access and publication together. Never commit account changes on prompt, abandoned draft or failed publication. |
| Edit published terms | Check the expected revision and absence of pending or confirmed attempts under the trip lock. Validate the replacement as for publication, advance the terms revision and preserve prior booking snapshots. |
| Request | Require the displayed terms revision. Check eligibility, self-booking, history, calendar and current fit. Save one pending attempt with the agreed terms and quote. Allocate nothing. |
| Approve | Recheck pending state, passenger calendar and fit. Moving the entire quantity to confirmed is the allocation. Compute availability from committed confirmations. No independent seat counter can drift. |
| Reject or cancel one | Change only the targeted attempt from an allowed state. Record actor, time and applicable reason with the transition. Only leaving confirmed by cancellation frees capacity for resale. |
| Cancel trip | Close the trip and cancel every live attempt with the trip cause. Preserve earlier terminal history. Release allocations without reopening sales. No partial fan-out. |
| Depart or complete | Lock the trip and affected attempts. Expire pending attempts at departure. At owner completion or automatic closure, finish the trip and all remaining confirmations together. |
| Change contact or consent | Coordinate with the account's phone version. Commit invalidation with the profile change. Consent is independent of locked listing terms. Recheck both current versions and access on every private read. |
| Deactivate account | Under the affected account lock, enumerate affected future trips, lock them in order and recheck the cutoff. Commit account status and future cancellations together. Record a system cause for every affected live attempt, including those on the deactivated driver’s trips. Only remove commitments. Never acquire other participants' account locks after trip locks. |

Derive effective state from persisted facts and the server clock on every read and command. Persist due transitions idempotently with a recoverable sweep, including after downtime. A late sweep must never extend sales, consent or the completion window. Record the scheduled boundary separately from processing time. Reconcile dependent account writes, including profile updates and deletion, with these locks before enabling rides. Measure the cost of large cancellations and ensure a failed transaction cannot silently leave a partially deactivated account.

Require a caller-scoped command identifier for retries of creates and decisions. Bind it to the operation, target and payload, without storing raw sensitive inputs in retry records. Reauthorize retries. The same command returns the existing outcome with current permitted fields, even after a lost response. Reuse with changed input conflicts. A fresh request after cancellation requires a new identifier and attempt. Repeating cancellation of the same attempt can never touch a later attempt. Record each successful effect once. Bound waits and retries, retry the whole transaction on transient contention, and return a retryable failure on exhaustion. Never retry a business denial automatically.

## Alternatives and consequences

A trip lock alone protects the last seat but allows the same person to acquire conflicting journeys on different trips. A check for matching rows alone misses two simultaneous first commitments. An account lock adds contention for busy drivers, so keep writes short and measure wait times and cancellation fan-out. Avoid a stored availability counter and cross-service compensation. Both would introduce another state to reconcile. Index and bound the read projections during implementation.

Use disposable PostgreSQL and independent connections to verify interleavings and committed results. Keep confirmation disabled until R3 and R4 pass together. Preserve Flyway history and validate clean and populated upgrades. No schema or operational rollback is needed for this design record.
