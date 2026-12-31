# RideConnect product requirements

**Phase 4 design input.** [ADR 0008](../../../../../../../../docs/engineering/adr/0008-ride-rebuild.md) calls for a fresh implementation on `main`. The [Phase 4 roadmap](../../../../../../../../docs/engineering/ROADMAP.md#phase-4--design-and-build-the-ride-marketplace) defines delivery scope. Sections 4.2–4.5, 5 and 12 describe intended behavior. Resolve [open product questions](../../../../../../../../docs/engineering/phase-4.md#questions-for-r1) in R1 before treating the proposed states, seat quantities or rebooking limits as API or database contracts. Monetary penalties remain conceptual.

## 1. System Overview

### 1.1 Purpose
A ride-sharing platform where drivers publish trips and passengers browse and request reservations. First publication prompts for a driving license.

### 1.2 Objectives
- Enable efficient matching between drivers and passengers
- Provide a reliable booking workflow
- Ensure trust through ratings and controlled interactions
- Maintain secure, auditable user management

---

## 2. Definitions

- **Trip**: A planned journey published by a driver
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
Oversees moderation, system integrity, and enforcement. Only authorized server operators may grant or revoke this access.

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

#### 4.2.1 Trip Creation
On a first publish attempt, ask for a driving license if missing. Save it and add driver access alongside passenger access only when publication commits. A failed or cancelled publication leaves the account unchanged. Never display the license publicly.

Drivers must define the following fields.
- Origin and destination
- Vehicle details
- Departure date/time
- Available seats (≤ vehicle capacity)
- Price per seat
- Optional description

#### 4.2.2 Trip Lifecycle States
Trips must have states:
- **Draft** (visible only to driver)
- **Active** (searchable)
- **Full** (no seats available)
- **Cancelled**
- **Completed**

#### 4.2.3 Trip Management
- Edit trip before departure
- Cancel trip (penalties may apply)
- View all created trips

#### 4.2.4 Booking Management
- View booking requests
- Accept/reject requests
- View confirmed passengers

---

### 4.3 Passenger Functionality

#### 4.3.1 Trip Search
- Search by:
    - Origin
    - Destination
- Filters:
    - Price
    - Departure time
    - Driver rating
- Results:
    - Sorted by best match (nearest relevance)
    - Paginated
    - Cached for performance

#### 4.3.2 Trip Viewing
- View trip details
- View driver profile and rating

#### 4.3.3 Booking Requests
- Request multiple seats (≤ available capacity)
- Cancel request before acceptance (no penalty)
- Cancel accepted booking (penalties apply)

---

### 4.4 Booking System

#### 4.4.1 Booking States
- Pending
- Accepted
- Rejected
- Cancelled
- Completed

#### 4.4.2 Booking Rules
- Pending requests may exceed capacity
- Seats are reserved **only upon acceptance**
- System must prevent overbooking at acceptance time
- A passenger may request multiple seats per booking
- Duplicate bookings for the same trip must be prevented

#### 4.4.3 Concurrency & Atomicity
The following operations must be **atomic and race-condition safe**:
- Booking acceptance
- Seat allocation updates
- Cancellation seat release

---

### 4.5 Cancellation Policies

#### 4.5.1 Passenger Cancellation
- Before acceptance: no penalty
- After acceptance:
    - Penalty depends on:
        - Time remaining before departure
        - Trip duration
        - Seat price
    - Penalties include:
        - Partial payment
        - Full payment
        - Rating impact

#### 4.5.2 Driver Cancellation
- Penalties based on similar metrics
- Enforcement includes:
    - Temporary restrictions
    - Account suspension
    - Administrative review for repeated behavior

#### 4.5.3 Seat Handling
- Cancellation must immediately free reserved seats

---

### 4.6 Rating System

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

#### 4.7.2 Trip Oversight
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
- Users cannot book trips that conflict with their own trip schedules
- Trips cannot be modified after departure
- Booking acceptance final unless cancelled
- Ratings only after completion
- Seat availability must reflect accepted bookings only

---

## 6. Data Requirements

### 6.1 User Data
- Identity, authentication
- Internal ride permissions and separately audited operator grants
- Session and security metadata

### 6.2 Trip Data
- Locations, schedule, pricing
- Driver reference
- State

### 6.3 Booking Data
- Passenger-trip relation
- Seat count
- Status
- Timestamps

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
- Caching for frequent queries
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

- Log all actions:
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
5. Accepts/rejects
6. System updates seats and status

### 9.2 Trip Creation Flow
1. Driver creates draft
2. System validates
3. Trip becomes active

### 9.3 Rating Flow
1. Trip completed
2. Passenger rates
3. System updates aggregates

---

## 10. Constraints & Assumptions

- Limited geographic scope initially
- No payment system in phase 1 (penalties conceptual)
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

- One booking per passenger per trip
- One rating per passenger per trip
- Trip belongs to exactly one driver
- Soft delete enforced system-wide

---
