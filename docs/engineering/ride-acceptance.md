# Ride acceptance examples

These are future test oracles for the [agreed rules](ride-rules.md) and [transaction boundaries](adr/0009-ride-transactions.md). R1 reviews expectations only. Use synthetic accounts, controlled server time and disposable services. For each denial compare committed state before and after, including roles, history and seats. Verify the response and absence of unauthorized effects.

## R2 · Publication, schedule and discovery

| Case | Given and action | Expected result |
| --- | --- | --- |
| A1 · First publication | A verified, complete passenger saves a private draft. Abandon the license prompt, try a blank license, then force a failure after the account step. Finally publish successfully. | Each failure leaves the draft private and the account unchanged. Success commits driver and passenger access with the trip. A later publication preserves the license without prompting. Declining phone sharing never blocks publication. No ride response contains the license. |
| A2 · Eligibility | Incomplete profile, revoked session, guessed draft ID, forged owner, status or availability, or a different driver editing or cancelling. | Deny each invalid operation. Hide the private target. No ownership transfer or privilege change. |
| A3 · Boundaries | Try vehicles with 1, 2, 9 and 10 seats. In a five-seat vehicle offer 0, 3 or 5. Try fractional quantities, 0.000, 1.2, 999.999, 1000, negative, foreign or over-precise prices. | Only 2 and 9 pass the vehicle boundary cases. Only 3 passes those offers. Reject fractional quantities. Valid prices display 0.000, 1.200 and 999.999 TND. Eight seats at the maximum total 7,999.992 TND. Reject the rest without rounding. |
| A4 · Clock | Enter a Tunis journey from 23:10 to 00:10 the next day on a device set abroad. Try missing arrival, reversed dates, wrong offset and publication exactly at departure. | Render both dates in Africa/Tunis. Reject invalid intervals and late publication. A subsequent drive or ride starting at 00:39 conflicts, 00:40 passes. Test both insertion orders. |
| A5 · Search | Mix draft, cancelled, departed, full, unrated and equal-departure listings. Filter by route, price, time and rating. Follow a full trip link. Increase driver count. | Respect visibility and inclusive price limits, exclude the time upper bound, omit unrated drivers only for rating filters. Stable ID tie-breaks, bounded queries and pages, empty out-of-range page. Full detail by signed-in link only. |
| A6 · Guest | Query anonymous cards, attempt exact time or rating filters, open protected detail and submit a booking. Publish a description containing a contact link or markup. | Guest fields only. Reject disallowed filters and deny protected access. Reject links and obvious contacts. Render any accepted text inert. |

## R3 and R4 · Attempts, history and deadlines

| Case | Given and action | Expected result |
| --- | --- | --- |
| B1 · Original journey | Offer two seats. Request one, approve, cancel the confirmation, retry cancellation. | Availability goes 2 → 2 → 1 → 2 → 2. One release. Repeat the [prototype journey](../../LOCAL_DEVELOPMENT.md#inspect-the-ride-prototype) in a browser in R5. |
| B2 · Groups | Two groups each request two of three seats at 12.345 TND. Approve the first and try the second. | Each quote is 24.690 TND. One seat remains. Second stays pending. A third group requesting two from a stale listing fails. Cancel the first, then explicitly approve the second. One seat remains. |
| B3 · Duplicate | Try self-booking, zero seats, more seats than available, a second pending attempt, a second attempt after confirmation and rejection of a confirmation. | All denied. Passenger withdrawal or cancellation permits a fresh attempt with current terms and a new reference. A delayed retry on the old attempt cannot cancel the new one. |
| B4 · Decision history | Reject a request. On another trip try driver cancellation of a confirmed group without a category, then use “booking mistake”. | Rejection leaves availability unchanged. Missing category fails. Valid cancellation releases the entire group once, records the reason and shows it only to the pair. Neither group can rebook its respective trip, even after edits. |
| B5 · Edit race | Try changing price or vehicle with pending and confirmed attempts. After all are withdrawn or cancelled, edit and submit an old quote. Race a fresh request with another edit. | Live attempts lock every term. The revised offer preserves historical quotes. A schedule edit ignores the trip’s old interval but must respect the gap to other commitments. Stale terms conflict even if seats fit. Either edit wins and the request fails, or request wins and edit fails. |
| B6 · Trip cancellation | Cancel a full trip with pending, confirmed and already rejected attempts. Repeat. | Cancel live attempts together, preserve rejection and release once without resale. A forced mid-command failure leaves all rows unchanged. |
| B7 · Departure | Hold a decision until exactly departure. Attempt edits, requests, approval and cancellation. Delay the scheduled worker. | Pending expires, confirmed stays confirmed, all pre-departure writes fail. No late sale or cancellation even after waiting on a lock. |
| B8 · Completion | Try completion just before planned arrival and at arrival. Try owner completion on another open journey exactly 24 hours after arrival with the worker delayed. | Early completion fails. At arrival the owner can complete. At the fallback boundary automatic closure already applies. Each trip and its confirmed bookings close once. No attendance or rating inferred. No extra calendar or contact time. |

## R4 · Independent PostgreSQL transactions

Synchronize competing connections, exercise both orders where possible and inspect committed rows from a fresh transaction after every run. Include retries after a lost response. Repeat races before enabling confirmation.

| Case | Race | Allowed committed result |
| --- | --- | --- |
| C1 | Twenty distinct pending one-seat approvals for the final seat | Exactly one confirmed, nineteen pending, zero available. Duplicate approval allocates nothing further. |
| C2 | Two approvals for the last two seats, each requesting two | One entire group confirmed. Concurrent retries of its cancellation restore exactly two seats once. The other group remains pending. |
| C3 | Approve versus withdraw, reject or cancel trip | Withdrawal or rejection first prevents approval. Approval first makes a withdrawal or rejection stale. Trip cancellation first blocks approval. Cancellation after approval closes the confirmation and releases its seats once without resale. |
| C4 | In separate runs for one passenger, race two approvals on overlapping trips and race approval against publication of a conflicting drive | With two otherwise valid conflicting writes, exactly one commits, even on an initially empty calendar. The other pending request can remain pending. No disclosure of the conflicting journey. Repeat at 29 and 30 minutes with capacity available. Both can succeed at 30. |
| C5 | Two simultaneous creates by one requester, or replay a committed decision | One live attempt. Exact retry returns the authorized result. Reusing the identifier with another payload conflicts. No duplicate allocation or release. |
| C6 | Deactivate during approval or publication | Future commitments close or fail to open. No sale remains on an inactive driver's trip. Deactivation records a system cause for affected live attempts. A passenger’s cancelled seats on another active trip return once. Existing journeys underway close on schedule. Restore access without restoring commitments. |

## R5 · Integrated browser and privacy checks

- **D1.** Use separate driver and requester browser contexts, plus guest and unrelated accounts. Exercise the license prompt, search pagination, stale availability, group approval and confirmed cancellation. Check accessible labels, keyboard use, mobile views, loading, empty, error and refresh paths. Confirm stored effects.
- **D2.** Compare response fields with the [matrix](ride-rules.md#permission-and-field-visibility-matrix), including direct IDs, history, list pages, sign-out and retries. Neither a bystander nor an unrelated administrator sees a private trip or booking. One confirmed requester never sees another. Verify logs, telemetry and caches contain no private values.
- **D3.** Exercise all four phone consent combinations. Only two opt-ins plus confirmation reveal numbers to that pair. Meeting and vehicle details require confirmation even with both opt-ins. Withdraw consent, change the number, change it back and re-consent. Neither number may reappear prematurely. Cancellation, deactivation or planned arrival cuts off coordination even while completion waits. History keeps no contact fields.
