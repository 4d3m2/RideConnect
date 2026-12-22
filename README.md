# RideConnect

**Resuming development?** Start with the [current handoff](docs/engineering/HANDOFF.md), [contribution rules](CONTRIBUTING.md) and [local commands](LOCAL_DEVELOPMENT.md). The [engineering backlog](docs/engineering/ROADMAP.md) tracks progress. AI sessions should read [AGENTS.md](AGENTS.md) first.

## Overview

RideConnect is a ride-sharing project with an implemented backend authentication and user management platform, plus a Next.js frontend focused on auth flows and a protected dashboard. The current codebase includes:

* Backend: Spring Boot 4, Spring Security, JWT access/refresh cookies, OAuth2 login, email verification, password reset, Redis, Flyway, and user/account management.
* Frontend: Next.js 16 + React 19 + TypeScript auth UI, custom Axios client, and cookie-based session refresh.

The trip and booking prototype lives on `master`. Work on `main` follows the [integration decision](docs/engineering/adr/0001-delivery.md).

---

## Current Status

### Implemented

* Backend authentication and authorization
* Local user registration/login
* Email verification flow
* Password reset flow
* Google OAuth2 configuration. The GitHub button has no corresponding provider registration in the checked-in configuration.
* JWT access + refresh token handling
* HTTP-only cookie session management
* Redis integration and caching support
* Flyway database migration support
* Backend module docs in `backend/src/main/java/com/example/RideConnect/docs`
* Frontend auth pages: login, register, forgot password, reset password, verify email, OAuth2 callback, dashboard

### Not yet implemented

* Trip publishing, search, and booking
* Driver/passenger trip lifecycle management
* Payment or messaging integration
* Full admin oversight features beyond auth

---

## Tech Stack

### Backend

* Java 21
* Spring Boot 4.0.5
* Spring Security
* Spring Data JPA / Hibernate
* Flyway
* PostgreSQL
* Redis
* JJWT
* Spring Mail

### Frontend

* Next.js 16.2.4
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

These commands assume local configuration and services are already available. See the [local guide](LOCAL_DEVELOPMENT.md) before starting, especially if you want to disable outgoing mail.

### Backend

Start the API from the repository root.

```bash
cd backend
./mvnw spring-boot:run
```

The backend listens on `http://localhost:8080` by default.

### Frontend

In a second terminal at the repository root, install dependencies and start the app.

```bash
cd frontend
npm ci
npm run dev
```

The frontend listens on `http://localhost:3000` by default.

---

## Environment Configuration

The backend currently requires `backend/src/main/resources/secrets.properties`, even for the test profile. This private file is ignored by Git and absent from a fresh checkout. Self-contained tests and example configuration are tracked under C1 in the [backlog](docs/engineering/ROADMAP.md).

### Important backend variables

* `spring_datasource_url`
* `spring_datasource_username`
* `spring_datasource_password`
* `spring_jpa_hibernate_ddl_auto`
* `spring_jpa_show_sql`
* `REDIS_HOST`
* `REDIS_PORT`
* `REDIS_PASSWORD`
* `MAIL_HOST`
* `MAIL_PORT`
* `MAIL_USERNAME`
* `MAIL_PASSWORD`
* `MAIL_FROM_NAME`
* `JWT_ACCESS_SECRET`
* `JWT_REFRESH_SECRET`
* `GOOGLE_CLIENT_ID`
* `GOOGLE_CLIENT_SECRET`
* `FRONTEND_URL`
* `REDIRECT_URI`

### Frontend variables

* `NEXT_PUBLIC_API_URL` — overrides the default backend URL `http://localhost:8080`

---

## Useful Commands

### Backend

* `./mvnw spring-boot:run`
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
