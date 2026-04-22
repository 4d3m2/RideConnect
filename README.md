# Ride-Sharing Platform

## Project Description

A ride-sharing platform where drivers publish trips and passengers search and request bookings. The system is designed with a strong focus on consistency, scalability, and reliability, ensuring safe concurrent booking operations and a clear separation of concerns across services.

This project is currently in the **concept and design phase**.

---

## Goals

* Provide a reliable and consistent booking workflow
* Ensure concurrency-safe seat allocation (no overbooking)
* Enable efficient trip discovery and matching
* Maintain a clean, scalable architecture
* Support auditability and secure user management
* Lay a strong foundation for future extensions (payments, messaging, mobile)

---

## Non-Goals (Phase 1)

* Payment processing integration
* Real-time messaging system
* Advanced recommendation engine
* Microservices architecture (initially monolithic)
* Native mobile applications

---

## Tech Stack

### Backend

* **Spring Boot** (Java)
* **Spring Security** (authentication & authorization)
* **JPA / Hibernate** (ORM)

### Frontend

* **Next.js** (React framework)

### Database

* **PostgreSQL**

### Caching

* **Redis**

  * Search result caching
  * Frequently accessed data

### Infrastructure (Planned)

* Reverse Proxy (e.g., Nginx)
* Docker (containerization)
* CI/CD pipeline (future)

---

## High-Level Architecture

```
[ Browser ]
      ↓
[ Next.js Frontend ]
      ↓
[ Reverse Proxy ]
      ↓
[ Spring Boot Backend ]
      ↓
 ┌───────────────┬───────────────┐
 │               │               │
[ PostgreSQL ]  [ Redis Cache ]
```

### Request Flow

1. User interacts via browser
2. Request hits Next.js frontend
3. Forwarded through reverse proxy
4. Backend processes request
5. Data retrieved from:

   * Redis (if cached)
   * PostgreSQL (fallback / persistence)
6. Response returned to client

---

## Project Structure (Backend)

Enterprise-grade layered architecture:

```
src/main/java/com/project/

├── config/          # Security, Redis, Web config
├── controller/      # REST controllers (API layer)
├── service/         # Business logic
├── repository/      # Data access (JPA repositories)
├── model/           # Entity models (database mapping)
├── dto/             # Data Transfer Objects
├── mapper/          # Entity <-> DTO mapping
├── exception/       # Custom exceptions & handlers
├── security/        # Authentication & authorization logic
├── util/            # Utility classes
└── Application.java
```

### Key Principles

* Clear separation of concerns
* DTO-based API boundaries
* Transactional service layer
* Repository abstraction over persistence
* Centralized exception handling

---

## Core Features

### Authentication & Users

* Registration with email verification
* Secure login/logout (JWT-based)
* Profile management

### Trips (Driver)

* Create, update, cancel trips
* Define route, time, pricing, seats
* Manage trip lifecycle (draft → active → completed)

### Search (Passenger)

* Search by origin/destination
* Filtering (price, time, rating)
* Pagination + caching

### Booking System

* Booking requests (pending → accepted/rejected)
* Multi-seat booking support
* Strict overbooking prevention
* Atomic operations for:

  * Booking acceptance
  * Seat updates
  * Cancellation handling

### Cancellation Logic

* Passenger and driver cancellation policies
* Time-based penalties (conceptual in phase 1)
* Immediate seat release

### Ratings

* Post-trip rating system
* One rating per passenger per trip
* Aggregated driver score

### Admin (Planned)

* User moderation
* Trip oversight
* System monitoring

---

## Getting Started (Planned)

### Prerequisites

* Java 17+
* Node.js (LTS)
* PostgreSQL
* Redis
* Docker (optional)

### Setup خطوات (Expected)

#### 1. Clone repository

```bash
git clone <repo-url>
cd project
```

#### 2. Backend setup

```bash
cd backend
./mvnw spring-boot:run
```

#### 3. Frontend setup

```bash
cd frontend
npm install
npm run dev
```

#### 4. Configure environment variables

* Database connection (PostgreSQL)
* Redis configuration
* JWT secrets

---

## Status

**Current Phase:**

* Requirements defined
* Architecture designed
* No implementation yet

**Next Steps:**

* Define database schema
* Set up project scaffolding (backend + frontend)
* Implement authentication module
* Implement core booking flow (MVP)

---

## Notes

The system is designed with scalability and correctness in mind from the start, especially around concurrency-sensitive operations like booking and seat allocation.
Implementation will prioritize correctness over feature breadth in early stages.
