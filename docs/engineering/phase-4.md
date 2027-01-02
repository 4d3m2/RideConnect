# Phase 4 · Ride marketplace planning

**2026-12-31 · Planning baseline.** The maintainer chose a fresh build after comparing local `master` at `a8d2773` with `main` at `e73bd50`. [ADR 0008](adr/0008-ride-rebuild.md) records why. The [eight milestones](ROADMAP.md#phase-4--design-and-build-the-ride-marketplace) retain the original R1–R5 IDs. No ride code, API, migration or product policy was implemented in this planning change.

## Questions for R1

The [R1 review](phase-4.1.md) resolved the following original questions on 2027-01-02. See the [product requirements](../../backend/src/main/java/com/example/RideConnect/docs/requirement_specifications.md) and [prototype observations](phase-0.md#prototype-recovery) for context.

| Decision | Example the agreed design must answer |
| --- | --- |
| Lifecycle and visibility | Who can see a draft, a full trip or a passenger list? Is full a derived condition? Which edits remain legal after confirmation or departure? |
| Schedule and time | Which time zone applies at entry and display? Can a passenger book a ride starting exactly when another ends? How do driving and riding commitments interact? |
| Vehicle and seat quantities | Does capacity include the driver? How many seats can one request cover? What happens when two people request the last two seats? |
| Booking history | Which states count as duplicates? Can a passenger request again after rejection or cancellation? Which history stays visible to each participant? |
| Cancellation | Which actor can cancel before and after confirmation? What happens to pending and confirmed bookings when a driver cancels the trip? |
| Money | Which currency, precision and rounding rules apply per seat and per booking? What happens to a confirmed price if the trip changes? |

## R1 deliverables

- Write trip and booking transition tables with actor, preconditions, resulting state, seat effect and rejected behavior. Define the transaction boundary for first publication, approval, cancellation and conflicting schedules.
- Map each action and response field to its permitted audience. Include bystanders, owners, passengers and any approved moderation role. Keep the [account contract](../../backend/src/main/java/com/example/RideConnect/docs/users.md) and [first-publication rule](adr/0003-account-access.md).
- Write acceptance examples for successful and denied journeys. Include a failed first publication, competing approvals, repeated cancellation and a stale search result. Pending requests reserve nothing. The server must recheck availability at approval.
- Reconcile the requirements and roadmap with the agreed decisions, including exclusions and remaining risks. Keep implementation for the subsequent milestones.

## Planning evidence

Branch `docs/ride-rebuild` started at `e73bd50` after [PR #15 and successful main CI](phase-3.5.md#test-integration-and-local-cleanup). [PR #16](https://github.com/4d3m2/RideConnect/pull/16) merged as `5ef0af8` and [main push CI](https://github.com/4d3m2/RideConnect/actions/runs/53047121643) passed. See the [R1 record](phase-4.1.md) for the design review. Keep the [production security follow-ups](ROADMAP.md#phase-35--security-review) visible throughout delivery.

Local checks passed for 167 relative links and anchors across 13 Markdown files, the [read-only inspection commands](../../LOCAL_DEVELOPMENT.md#inspect-the-ride-prototype), all eight unchecked milestones and their work IDs. The proposed title passed `npm run check:message` and `git diff --check main` passed. Application tests were skipped for this documentation-only change.

**2026-12-31 · [PR #16](https://github.com/4d3m2/RideConnect/pull/16) review.** Verified the local guide and its evidence links in a `git clone --single-branch --depth 1 --no-local` of the planning branch with the patch applied. Neither `master` nor `a8d2773` was present. The recorded HTTP journey supports comparison only. Browser and concurrency checks remain open.
