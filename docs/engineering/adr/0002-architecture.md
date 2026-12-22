# ADR 0002 · Evolve a modular monolith

**Accepted in Phase 0, 2026-12-22.** Package moves will be incremental.

Account, trip and booking rules share data and need coordinated transactions. Keep one Spring Boot application, PostgreSQL as the source of truth, Redis for bounded supporting work and Next.js for the web client.

Organize new backend code by capability. Each capability exposes a small application API, owns its domain rules and isolates infrastructure adapters. Depend on another capability's public API instead of its internal repositories. Choose the trip and booking transaction boundary together before implementing seat changes. Keep shared code small. Add architecture tests around new boundaries and migrate older layers in focused changes.

On the frontend, keep route files small, group feature logic with its contracts and tests, and share UI primitives and session handling. Introduce additional state libraries only for a demonstrated need.

We considered retaining global technical layers, rewriting everything and extracting services. Incremental modules preserve the working auth flows and allow local transactions. They require explicit dependency checks. Revisit service extraction when independent scaling, availability or ownership needs justify the coordination cost.
