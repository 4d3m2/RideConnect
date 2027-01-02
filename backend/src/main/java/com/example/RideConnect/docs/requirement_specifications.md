# RideConnect product requirements

**Phase 4.1 design.** The [trip and booking rules](../../../../../../../../docs/engineering/ride-rules.md) define the Phase 4 journeys, transitions and visibility. See [acceptance examples](../../../../../../../../docs/engineering/ride-acceptance.md), [transaction boundaries](../../../../../../../../docs/engineering/adr/0009-ride-transactions.md) and the [delivery roadmap](../../../../../../../../docs/engineering/ROADMAP.md#phase-4--design-and-build-the-ride-marketplace). Build from scratch under [ADR 0008](../../../../../../../../docs/engineering/adr/0008-ride-rebuild.md). These rules describe planned behavior. Ratings submission, moderation, payments and penalties remain outside Phase 4.

## 1. System Overview

### 1.1 Purpose
A ride-sharing platform where drivers publish trips and passengers browse and request reservations. First publication prompts for a driving license only if one is missing.

### 1.2 Objectives
- Enable efficient matching between drivers and passengers
- Provide a reliable booking workflow
- Ensure trust through ratings and controlled interactions
- Maintain secure, auditable user management

---

## 2. Definitions

- **Trip**: A planned journey that starts as a private draft
- **Booking**: A passenger’s request to reserve one or more seats on a trip
- **Rating**: Feedback score given after trip completion
- **User**: Any registered participant (driver, passenger, admin)

---

## 3. Actors

### 3.1 Passenger
Searches trips and requests bookings.

### 3.2 Driver
Creates trips and manages bookings.

### 3.3 Administrator
Manages accounts. Only authorized server operators may grant or revoke this access. Administration grants no additional access to rides in Phase 4.

---

## 4. Functional Requirements

### 4.1 User Registration & Authentication

#### 4.1.1 Registration
- New local and Google accounts start as passengers. Follow the [account contract](users.md) for profile and verification requirements.
- Users cannot view or select roles. Administration requires explicit server approval.

#### 4.1.2 Authentication
- Login/logout supported
- Invalid attempts handled securely

#### 4.1.3 Profile Management
- View and update profile
- Change/reset password

---

### 4.2 Driver Functionality

- A complete, active, verified account can save a private draft. On publication prompt for a missing driving license. Commit it and driver access alongside passenger access with the trip. Preserve an existing license. Failure or abandonment leaves the account unchanged.
- Specify origin, destination, meeting points, vehicle, total seats including the driver, passenger seats offered, dated departure and arrival in Africa/Tunis, and exact TND per seat. Allow free rides and an optional short public description. Phone sharing is optional.
- [Trip transitions](../../../../../../../../docs/engineering/ride-rules.md#trip-transitions) cover draft, published, in progress, completed and cancelled. Full is derived. Only the owner manages the trip. Lock all terms while any request is pending or confirmed.
- Review the trip's requests, approve or reject pending groups, cancel individual confirmations with a recorded category, or cancel the trip before departure. Complete at or after planned arrival. The system closes it 24 hours after planned arrival if needed.

### 4.3 Passenger Functionality

- [Discover trips](../../../../../../../../docs/engineering/ride-rules.md#discovery) by route, per-seat price, departure time and driver rating. Guests see limited cards. Signed-in results use departure and trip ID ordering and include a public driver summary. Keep private details out of results.
- Request seats for the traveling requester and unnamed companions as a single group. Review the quote. A passenger sees only their own attempts. Reveal phone numbers only to mutually consenting confirmed pairs until planned arrival, subject to the [visibility rules](../../../../../../../../docs/engineering/ride-rules.md#permission-and-field-visibility-matrix).

### 4.4 Booking System

- [Booking transitions](../../../../../../../../docs/engineering/ride-rules.md#booking-transitions) cover pending, confirmed, rejected, cancelled, expired and completed. Only confirmed groups allocate seats. Check the full quantity at request and approval. Pending totals can exceed the offer.
- Check [both roles on one calendar](../../../../../../../../docs/engineering/ride-rules.md#schedule). Allow overlapping pending requests. Recheck schedule and availability atomically on approval. Expire pending requests at departure.
- Keep decisions, seat effects and history consistent under contention, retries and failure. Never partially accept a group or automatically fill a vacancy.

### 4.5 Cancellation Policies

- Until departure the requester can withdraw or cancel the whole group and make a fresh request if still eligible. No seat guarantee carries over. Rejection and individual driver cancellation bar a new request on the same trip.
- A cancelled confirmation releases its full quantity once. Trip cancellation closes every live attempt in one transaction. Account deactivation cancels future participation. Preserve restricted participant history.
- Defer monetary penalties, rating impacts, automated sanctions and administrative review policies.

---

### 4.6 Rating System (future)

#### 4.6.1 Submission
- Allowed only after trip completion
- Includes:
    - Score (1–5)
    - Optional comment

#### 4.6.2 Constraints
- One rating per passenger per trip
- Must be submitted within 24 hours
- Self-rating is prohibited

#### 4.6.3 Aggregation
- Driver rating includes:
    - Average score
    - Total ratings

---

### 4.7 Administrative Functionality

#### 4.7.1 User Management
- View all users
- Suspend/restore accounts
- Soft delete accounts (no hard deletion)

#### 4.7.2 Trip Oversight (future)
- View all trips
- Remove inappropriate/fraudulent trips (soft delete)

#### 4.7.3 Monitoring
- Access system logs
- Monitor activity and trends

---

## 5. Business Rules

- Authentication required for protected actions
- A driver cannot book their own trip
- A user may act as both driver and passenger
- Driving and confirmed riding commitments require at least 30 minutes between planned arrival and next departure
- At departure close listing edits, new requests, booking decisions and cancellations. Phone consent can still change until planned arrival. Completion follows the trip rules
- Confirmations remain in effect until cancellation or completion
- Ratings only after completion
- Pre-departure availability equals seats offered minus confirmed quantities

---

## 6. Data Requirements

### 6.1 User Data
- Identity, authentication
- Internal ride permissions and separately audited operator grants
- Session and security metadata

### 6.2 Trip Data
- Public route, restricted meeting points, vehicle, offer, schedule, pricing and terms revision
- Driver reference
- State

### 6.3 Booking Data
- Passenger-trip relation
- Seat count and agreed quote
- Attempt state, cause, actor and timestamps
- Restricted contact consent and revocation history

### 6.4 Rating Data
- Score, feedback
- Linked to driver and trip

---

## 7. Non-Functional Requirements

### 7.1 Security
- Password hashing
- Token-based authentication:
    - 15-minute access tokens
    - 7-day refresh tokens
- Token reuse detection (global session revocation)
- Session management:
    - Per-session revocation
    - Global logout
- Secure password reset (token + email)
- Rate limiting per endpoint
- Protection against timing attacks

### 7.2 Performance
- Fast search responses
- Pagination required
- Consider caching public summaries after measurement. Never cache private ride responses in a shared cache
- Support concurrent users without inconsistency

### 7.3 Reliability
- Booking operations must be atomic
- Prevent overbooking
- Ensure data consistency

### 7.4 Usability
- Intuitive interfaces
- Clear booking flow

### 7.5 Maintainability
- Support future:
    - Messaging
    - Payments
    - Mobile apps

---

## 8. Audit & Logging

- Audit actions with restricted access and minimal metadata. Exclude contact details, license numbers, precise locations and request bodies.
    - Authentication events
    - Bookings
    - Cancellations
    - Ratings
    - Admin actions
- All records must include timestamps
- Soft delete must preserve historical data

---

## 9. Core Workflows

### 9.1 Booking Flow
1. Passenger searches
2. Selects trip
3. Submits booking
4. Driver reviews
5. Driver approves or rejects the pending request
6. System records the decision and allocates the entire group only on approval

### 9.2 Trip Creation Flow
1. A passenger with a complete profile saves a private draft
2. The owner supplies a missing license and can opt into phone sharing
3. The system checks eligibility, trip terms and schedule, then commits publication and driver access together

### 9.3 Rating Flow (future)
1. Trip completed
2. Passenger rates
3. System updates aggregates

---

## 10. Constraints & Assumptions

- Tunisia only in Phase 4
- No payment or penalty enforcement in Phase 4
- Real-time communication optional

---

## 11. Future Enhancements

- Messaging system
- Payment integration
- Notifications
- Recommendation system
- Passenger rating system
- Driver reliability metrics

---

## 12. Core Constraints

- One live attempt per requesting account per trip. Preserve terminal attempts
- One rating per passenger per trip
- Trip belongs to exactly one driver
- Soft delete enforced system-wide

---
