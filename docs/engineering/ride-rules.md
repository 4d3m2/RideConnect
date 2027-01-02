# RideConnect trip and booking rules

Phase 4 product design for a single journey in Tunisia. [Review record](phase-4.1.md) · [Requirements](../../backend/src/main/java/com/example/RideConnect/docs/requirement_specifications.md) · [Acceptance examples](ride-acceptance.md) · [Transaction boundaries](adr/0009-ride-transactions.md) · [Delivery milestones](ROADMAP.md#phase-4--design-and-build-the-ride-marketplace)

## What a passenger requests

A trip has one driver, one vehicle and one origin-to-destination journey. The account making the request travels with the group and occupies one of its seats. Every seat covers the entire journey. Collect no companion names or contact details. Among group members, only the requester has a booking, cancellation rights and a checked schedule.

**Listing.** Choose distinct Tunisian localities from an approved list and specify private pickup and drop-off landmarks. Allow an optional public plain-text description up to 200 characters. Label it as visible to guests before publication, show a preview, prohibit personal details and precise meeting points, reject obvious contact information and links, and escape output. No markup or automatic link rendering. Automated checks cannot catch every intentional or accidental disclosure.

**Capacity.** Require make, model, color and an integer total of 2–9 physical seats including the driver. Collect no license plate. The driver chooses an integer offer between one and total seats minus one. Available seats before departure equal the offer minus the sum of confirmed quantities. Full means zero available seats. Neither availability nor full is client input. Pending quantities may exceed the offer in aggregate. At request and approval, the entire positive integer quantity must fit. Never partially fill or automatically promote a request.

**Price.** Quote TND per seat. Accept 0.000 (free) through 999.999 inclusive with at most three fractional digits. The maximum group quote is 7,999.992 TND for eight seats. Display three digits, padding with zeros. Reject negatives, excess precision, exponent notation, other currencies and out-of-range amounts or products. Use exact decimal input and checked arithmetic in millimes. Never round, convert currencies or use binary floating point. The server calculates the total as quantity × unit price and records both amounts and currency with the request. Confirmation honors that quote. No collection, refunds, fees or penalties in Phase 4.

For a five-seat car offering three seats at 12.345 TND, a request for two quotes 24.690 TND. Before approval three seats remain. After approval one remains. The driver cannot offer five seats. A price of 12.3456 fails validation even if the client would display 12.346.

## Schedule

Enter both departure and planned arrival as dated local times in `Africa/Tunis`, to the minute. Show both dates and the zone, including on overnight journeys and when the device is abroad. The server resolves the local times to instants. Reject nonexistent or ambiguous local times, conflicting offsets and missing dates. Exchange unambiguous instants with zone context. Compare instants on the server. Arrival must be strictly later than departure. Publishing and all pre-departure actions require server time strictly before departure, checked again after waiting for concurrent writers.

For one account, published driving trips and confirmed passenger trips share **one calendar**. Include full trips and retain the gap after a journey ends. Cancelled commitments drop out immediately. For any two journeys ordered by departure, require the later departure to be at least **30 elapsed minutes** after the earlier planned arrival, whatever the route or role. This is a minimum buffer. It cannot guarantee a feasible transfer.

Check against commitments at publication, published schedule edits, request and approval. For an edit, compare the replacement schedule with the owner’s other commitments. Drafts and pending requests reserve no time. Two pending requests may overlap. Approval of one can make the other ineligible. Leave the other pending until it can be approved, is rejected or withdrawn, or closes with the trip. Return a generic conflict to the deciding driver without revealing another trip, time or role.

A passenger arriving at 10:00 cannot publish a departure at 10:00 or 10:29. At 10:30 the gap passes. The same rule applies in reverse when the later journey already exists. For arrival at 23:50, the earliest next departure is 00:20 the following day.

## Trip transitions

The creator is the permanent owner. An active, verified passenger with a complete profile can prepare a private draft before gaining driver access. Use the [account publication rule](adr/0003-account-access.md). Ask for a missing license at publication only. An existing license cannot be replaced here. Recording a number does not verify driving qualifications.

| From and action | Actor and conditions | Result and seat effect | Refusal |
| --- | --- | --- | --- |
| New → save | Creator, permitted fields only | Draft, private, no seats for sale | No draft on invalid input |
| Draft → edit | Owner, incomplete terms allowed | Draft, no allocation | Deny other callers |
| Draft → publish | Owner, complete valid terms, eligible account, calendar clear, future departure | Published, whole offer open, driver access committed | Retain draft and prior account state |
| Draft → discard | Owner | Cancelled, remains private, no seats | Cannot discard a published trip |
| Published → edit | Owner before departure, current revision, no pending or confirmed attempts, all publication checks pass | Published with a new revision and recalculated offer | Conflict on stale revision or locked terms |
| Published → cancel | Owner before departure, even if full | Cancelled, all live attempts cancelled atomically, no resale | No cancellation at or after departure |
| Published → account deactivated | System before departure | Cancelled with all live attempts, no resale | Never reopen on reactivation |
| Published → depart | System at departure | In progress, sales closed, pending attempts expire, confirmed groups retained | No early start by a user |
| In progress → complete | Owner at or after planned arrival and strictly before the 24-hour fallback | Completed, confirmed groups complete together, no resale | Deny early completion and other callers |
| In progress → close | System at planned arrival plus 24 elapsed hours if still open | Completed once with the same group effects | Never overwrite an earlier completion |

Between arrival and closure show “awaiting completion” to participants. The calendar uses planned arrival even if the driver has yet to close the trip. Scheduled changes take effect at the boundary even if background work is late. Completion records closure only. It establishes neither attendance nor a payment or rating entitlement.

Full is a display condition on a published trip. A confirmed cancellation may reopen it without republication. Every term, including description, price and vehicle, locks while even one live attempt exists. Once the last closes before departure, the driver may edit the listing. Historical attempts keep their original route, schedule and quote. The same trip identity still enforces rejection and driver cancellation restrictions. To replace a journey while commitments remain, cancel the trip and publish a new one. Never transfer groups without a fresh request.

## Booking transitions

One **live** attempt (pending or confirmed) per requesting account and trip. A new request never overwrites history. Quantities cannot be edited. Changing a quantity requires cancelling the whole group and requesting again, risking the loss of those seats. All human actions below require a published trip strictly before departure.

| From and action | Actor and conditions | Result and seat effect | Refusal |
| --- | --- | --- | --- |
| No history or last attempt cancelled by requester → request | Eligible non-owner, current terms, schedule clear, whole group fits | New pending attempt, zero reserved | Deny self, duplicate, barred history, conflict or stale terms |
| Pending → approve | Trip owner, eligible participants, calendar clear, whole group still fits | Confirmed, allocate requested quantity once | On conflict or shortage leave pending and allocate nothing |
| Pending → reject | Trip owner | Rejected, no seat effect, no rebooking | Cannot reject a confirmation |
| Pending → withdraw | Requester | Cancelled by requester, no seat effect, may rebook | Cannot withdraw another group |
| Confirmed → cancel group | Requester | Cancelled by requester, restore whole quantity once, may rebook | Cannot cancel another group |
| Confirmed → cancel group | Trip owner with a required category | Cancelled by driver, restore whole quantity once, no rebooking | Reject missing, unknown or free-text reasons |
| Pending or confirmed → trip cancelled | System in the owner’s voluntary trip cancellation transaction | Cancelled by trip, release confirmed quantities only, no rebooking | No partial cancellation of the trip |
| Pending or confirmed → account deactivated before departure | System on requester or driver deactivation, including cancellation of the driver’s trip | Cancelled by system, release confirmed quantity once, no rebooking | No change to departed trips |
| Pending → expire | System at departure | Expired, zero seats, no rebooking | No late decision |
| Confirmed → complete | System with trip completion | Completed, quantity retained in history, no resale | No independent passenger completion |

Driver cancellation of an individual group requires **safety**, **coordination failed** or **booking mistake**. Record the category, actor and time for audit and show the category to the affected requester. Collect no narrative. A trip cancellation has a separate cause and preserves any earlier decisions. No cancellation changes ratings or imposes account or financial penalties.

All unlisted transitions fail without mutation. Terminal attempts never reopen. Repeating an already applied decision has no second effect. Target a specific attempt and expected state. If approval wins a race with withdrawal, show the confirmation and require a fresh confirmed cancellation. Never turn a stale withdrawal into a different action silently.

## Discovery

List future published trips with available seats and an eligible driver. Remove full trips from results. A signed-in viewer can still open a full trip by link and see the Full badge. A cancellation that frees seats returns it to discovery. Hide drafts, cancelled trips and departed trips from discovery. Participants see their own records separately.

Guests see only a limited search card. Require a route and local calendar date. Permit price filtering, omit driver and precise time filters, and order by date, price and opaque listing ID. This limits inference from sorting and repeated narrow queries. Require sign-in for full detail. Bound public queries and throttle enumeration.

For signed-in search, filter by distinct origin and destination localities in Tunisia. Keep pickup and drop-off instructions separate from the searchable route. Use exact locality matching after trimming and case normalization. Filter by departure in a local date/time window (inclusive start, exclusive end), inclusive per-seat price bounds and minimum driver rating. Include unrated drivers unless a rating minimum is set. Use the existing nullable public rating. Defer rating creation, geographic ranking and recommendations.

Order signed-in results by earliest departure, then stable trip ID. Use bounded, zero-based pages with the existing [page envelope](../../backend/src/main/java/com/example/RideConnect/docs/users.md#permissions-and-responses), default 20 and maximum 100. Reject unknown, repeated or invalid parameters. Return empty content for a valid page beyond the end. Read page and count consistently within a request. Later pages may change. Project driver summaries with a bounded number of queries regardless of page size. A displayed revision identifies the terms the requester saw. A change in seat availability alone does not change those terms.

## Permission and field visibility matrix

Apply the [account contract](../../backend/src/main/java/com/example/RideConnect/docs/users.md) to each request. Signed-in means a current session and an active, verified account. Participation also requires a complete profile. A driver can participate as a passenger on other trips. Evaluate ownership and participation per resource. An administrator has only their ordinary participant rights here. The separate account directory grants no ride access.

| Action | Guest | Signed-in bystander | Trip owner | Requester on this trip |
| --- | --- | --- | --- | --- |
| Search | Limited | Yes | Yes | Yes |
| Open future published detail, including full | No | Yes | Yes | Yes |
| Create own draft | No | Complete profile | Complete profile | Complete profile |
| Read private draft, edit, discard or publish | No | No | Own only | No |
| Manage published terms, cancel trip or complete | No | No | Within transition rules | No |
| Request seats | No | Eligible non-owner | Never | Only after own cancellation |
| Read booking attempts | No | No | Own trips only | Own attempts only |
| Approve, reject or cancel a confirmed group as driver | No | No | Within transition rules | No |
| Withdraw request or cancel as passenger | No | No | No | Own live attempt only |
| Set or withdraw phone consent | No | No | Own choice per trip | Own choice per attempt |
| List all trips privately, moderate or change ownership | No | No | No | No |

Use separate allowlisted projections. Each row gives the maximum extra fields available in that context. A passenger's history grants no access to the current private trip. Never nest an account entity or a list of fellow passengers.

| View | Permitted audience and fields |
| --- | --- |
| Guest card | Opaque listing reference, origin and destination localities, local departure date, unit price and currency, available flag and optional public description. No account identifier, exact time or seat count. |
| Signed-in listing and detail | Guest fields plus trip ID and terms revision, dated departure and arrival, zone, offered and available counts, published or full display, driver public summary (`id`, `name`, `photo`, nullable `rating`). |
| Owner trip workspace | Owner only, including drafts and history. Own terms, vehicle and physical capacity, meeting points, state, timestamps, revision, own consent and license-needed prompt. |
| Booking decision list | Owner only. For each live attempt, booking reference, active requester's public summary, quantity, quote, status and request time. Keep confirmed groups separate from requests. |
| Own booking | Requester only. Booking reference, original route, dates, times and zone, driver public summary while live and active, quantity, quote and currency, state, timestamps and own consent. |
| Coordination | The owner and each confirmed requester privately, while both accounts are active and before planned arrival. Pickup and drop-off points and vehicle make, model and color. Apply the separate phone rule below. |
| Attempt history | Owner and the requester of that attempt only. Attempt and trip references, original locality pair, schedule, quantity, quote, state, transition times, actor type and applicable cancellation category. Show system closures generically. No counterparty profile, phone, vehicle or precise points. |

**Phone consent.** Offer an unchecked choice to the driver at publication for all confirmed requesters on that trip and to the requester per attempt for that driver. Declining never blocks a journey. Explain the audience, expiry and inability to retract a number already seen. Bind each choice to that account's current phone version. A new trip needs a new driver choice and a new attempt needs a new requester choice. Return numbers only on a private coordination read, in both directions for the same confirmed pair, when both are still active, have opted in and each consent matches its own current number version. Consent changes are separate from listing edits and booking decisions, including during the journey. Allow opt-in or withdrawal for the relevant live relationship before planned arrival. No passenger-to-passenger access. Never expose who declined.

At planned arrival or upon cancellation, end coordination access immediately. On withdrawal of consent or a phone change, suppress both numbers for affected pairs immediately, without cancelling rides. Require fresh opt-in from the withdrawing or changing account before resuming. Changing a number back does not revive consent. Do not snapshot phone numbers into booking history. Do not represent account phone numbers as verified.

**Account deactivation.** On suspension or soft deletion cancel the account's future published trips with all live attempts and its own future pending or confirmed attempts elsewhere. Use a distinct system cancellation cause, release confirmed quantities once and never reinstate cancelled commitments. A system-cancelled attempt bars a new request on that trip. Hide coordination data for affected pairs immediately. Trips already underway retain their schedule and close normally, including the automatic fallback. Keep restricted history, showing counterparties only a generic cancellation. Private drafts remain inaccessible while inactive.

**Response safety.** Omit all other fields, including license values, identity documents, surnames, email, private addresses, roles and session data. Derive actor, owner, resulting state, availability, totals and decision timestamps on the server. Treat expected state and revision solely as preconditions. Use bounded allowlists and plain text. Validate all writes against the existing session and cross-origin request protections. Reject unknown fields. Keep personal details out of public route fields. Enforce current session, ownership, request integrity, abuse controls and field filtering on the server, including paginated lists and retries. No private responses in shared caches. Use no-store for sensitive reads and clear stale views on sign-out or access changes. Keep phone numbers, meeting points, bodies and license values out of logs, traces, cache keys and analytics. Restrict audit access and record minimal identifiers, transition, time, cause and outcome.

For future versioned `/api/v1` contracts use typed errors. Expect 400 for malformed or invalid inputs, 401 for missing or invalid credentials on protected operations, 403 for visible but forbidden actions, 404 for missing or private out-of-scope resources, and 409 for stale terms, invalid transitions, conflicts or insufficient availability. Denials must not alter business state or reveal another person's activity. Return a refresh path for stale listings and retry guidance for transient failures.
