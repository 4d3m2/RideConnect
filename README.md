# RideConnect

**Resuming development?** Start with the [current handoff](docs/engineering/HANDOFF.md), [contribution rules](CONTRIBUTING.md) and [local commands](LOCAL_DEVELOPMENT.md). The [engineering backlog](docs/engineering/ROADMAP.md) tracks progress. AI sessions should read [AGENTS.md](AGENTS.md) first.

## Overview

RideConnect is a ride-sharing project with an implemented backend authentication and user management platform, plus a Next.js frontend focused on auth flows and a protected dashboard. The current codebase includes:

* Backend: Spring Boot 4, Spring Security, JWT access/refresh cookies, OAuth2 login, email verification, password reset, Redis, Flyway, and user/account management.
* Frontend: Next.js 16 + React 19 + TypeScript auth UI, custom Axios client, and cookie-based session refresh.

The [Phase 3.5 security review](docs/engineering/ROADMAP.md#phase-35--security-review) is complete. [Phase 4](docs/engineering/ROADMAP.md#phase-4--design-and-build-the-ride-marketplace) will build trips and bookings from scratch on the existing account platform. The [rebuild decision](docs/engineering/adr/0008-ride-rebuild.md) keeps the historical `master` prototype as a reference for journeys and visual design.

---

## Current Status

### Implemented

* Backend authentication and authorization
* Passenger-only signup and sign-in. [Administrator access](LOCAL_DEVELOPMENT.md#administrator-access) requires an operator grant and an enrolled TLS client certificate.
* [Account views](backend/src/main/java/com/example/RideConnect/docs/users.md) separate public summaries, owner profiles and admin support.
* Email verification flow
* Password reset flow
* Google OAuth2 sign-in when configured. GitHub login is unavailable.
* JWT access + refresh token handling
* HTTP-only cookie session management
* Redis integration and caching support
* Flyway database migration support
* [Trip foundation](docs/engineering/phase-4.2.md) with vehicle capacity, Tunis schedules, exact TND prices, driver eligibility and the V6 schema
* Backend module docs in `backend/src/main/java/com/example/RideConnect/docs`
* Frontend auth pages: login, register, forgot password, reset password, verify email, OAuth2 callback, dashboard

### Not yet implemented

* Trip publishing, search, and booking. First publication will request a missing driving license and add driver access within the publishing transaction.
* Driver/passenger trip lifecycle management
* Payment or messaging integration
* Full admin oversight features beyond auth

---

## Tech Stack

### Backend

* Java 21
* Spring Boot 4.2.1
* Spring Security
* Spring Data JPA / Hibernate
* Flyway
* PostgreSQL
* Redis
* JJWT
* Spring Mail

### Frontend

* Next.js 16.5.3
* React 19
* TypeScript 5.7.3
* Axios
* Radix UI
* Tailwind CSS 4
* ESLint + Prettier

### Root

* Run `npm ci` at the root to activate Husky, Commitlint and staged checks. See [installation and hooks](LOCAL_DEVELOPMENT.md#install-and-verify-the-hooks).

---

## Project Layout

```
backend/          # Spring Boot backend service
frontend/         # Next.js frontend app
README.md         # Root project overview and setup
package.json      # Repository hooks and validation commands
```

### Backend structure

```
backend/src/main/java/com/example/RideConnect/
  ├── account/        # directory and ride eligibility
  ├── trip/           # vehicle, seat offer, schedule and price rules
  ├── api/            # REST controllers
  ├── application/    # services, DTOs, ports
  ├── domain/         # entities and enums
  ├── infrastructure/ # persistence, security, email, queue, cache
  ├── common/         # config, validation, logging, rate limiting
  ├── docs/           # backend design and API documentation
  └── BackendApplication.java
```

### Frontend structure

```
frontend/src/app/           # Next.js app routes
frontend/src/components/    # UI and auth components
frontend/src/lib/           # API client, auth hooks, constants, utils
frontend/src/app/globals.css # global styles
```

---

## Local Setup

With JDK 21, Node 22.22.1 or newer in the 22.x line and Docker Compose v2, run these commands from the repository root on a POSIX host.

```sh
npm ci
npm --prefix frontend ci
npm run dev
```

Open [registration](http://localhost:3000/register) and follow the verification link in [Mailpit](http://127.0.0.1:18025). The [local guide](LOCAL_DEVELOPMENT.md#isolated-development-services) explains how to enable real SMTP and Google sign-in in the private root `.env` generated on first launch. Compose runs the three services. Maven and Next.js run on the host.

For isolated tests, use `(cd backend && ./mvnw clean test)` without any services or private settings. Use `verify` for the Docker-backed integration suite.

---

## Environment Configuration

Supply runtime settings through the environment or an explicit external Spring config location. See [the Spring configuration](backend/src/main/resources/application.yml) for required names. Keep credentials out of Git. Production requires separate credentials and signing keys, authenticated mail and a secure cookie policy. Never deploy the example values.

### Frontend variables

* `NEXT_PUBLIC_API_URL` — overrides the default backend URL `http://localhost:8080`

---

## Useful Commands

### Backend

* `npm run dev:backend` from the repository root for local development
* `./mvnw test`

### Frontend

* `npm run dev`
* `npm run build`
* `npm run lint`
* `npm run format`

---

## Notes

* The frontend uses HTTP-only cookies and transparent session refresh in `frontend/src/lib/api/client.ts`.
* The backend currently focuses on secure user authentication, authorization, and account workflows.
