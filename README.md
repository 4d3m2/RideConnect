# RideConnect

## Overview

RideConnect is a ride-sharing project with an implemented backend authentication and user management platform, plus a Next.js frontend focused on auth flows and a protected dashboard. The current codebase includes:

* Backend: Spring Boot 4, Spring Security, JWT access/refresh cookies, OAuth2 login, email verification, password reset, Redis, Flyway, and user/account management.
* Frontend: Next.js 16 + React 19 + TypeScript auth UI, custom Axios client, and cookie-based session refresh.

The ride/trip booking domain is still planned and not yet implemented in code.

---

## Current Status

### Implemented

* Backend authentication and authorization
* Local user registration/login
* Email verification flow
* Password reset flow
* OAuth2 social login (Google, GitHub)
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
* @tanstack/react-query
* Zustand
* Radix UI
* Tailwind CSS 4
* ESLint + Prettier

### Root

* Husky prepare script configured in `package.json`

---

## Project Layout

```
backend/          # Spring Boot backend service
frontend/         # Next.js frontend app
README.md         # Root project overview and setup
package.json      # Root npm config (husky prepare)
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
frontend/src/styles/        # global styles
```

---

## Local Setup

### Backend

1. Open a terminal in `backend`
2. Run:

```bash
cd backend
./mvnw spring-boot:run
```

The backend listens on `http://localhost:8080` by default.

### Frontend

1. Open a terminal in `frontend`
2. Install dependencies and start the app:

```bash
cd frontend
npm install
npm run dev
```

The frontend listens on `http://localhost:3000` by default.

---

## Environment Configuration

The backend reads `application.yml` and imports `classpath:secrets.properties`. Example values are present in `backend/src/main/resources/secrets.properties`.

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

* The frontend does not use `next-auth`; it uses a custom auth implementation with HTTP-only cookies and transparent refresh handling in `frontend/src/lib/api/client.ts`.
* The backend currently focuses on secure user authentication, authorization, and account workflows.
* The current codebase does not yet include a ride/trip booking engine.
