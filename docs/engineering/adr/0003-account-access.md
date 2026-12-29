# ADR 0003 · Keep account permissions under server control

**Accepted for Phase 3 on 2026-12-29.** [Account API](../../../backend/src/main/java/com/example/RideConnect/docs/users.md) · [Operator guide](../../../LOCAL_DEVELOPMENT.md#administrator-access)

## Context

V1 trusted role input from two HTTP creation paths. A verified email proves control of an inbox. It gives no evidence of an approved administrator. The earlier browser form hid the admin option, but clients could supply it directly. The by-ID cache also mixed private profile data with public reads.

## Decision

- Local and Google signup start as passenger only. Reject unexpected account inputs. Keep roles out of browser DTOs and newly issued tokens. Resolve the current account and active session in PostgreSQL for each authenticated request. Include only the public summary in a new Redis namespace.
- A verified, active account with a complete profile can become an administrator through the [operator script](../../../scripts/admin/admin-access.sql). Grant and revoke in a transaction that invalidates sessions and unused reset links. Authorize each administrative operation against an open grant in [V2](../../../backend/src/main/resources/db/migration/V2__admin_grants.sql). The new table starts empty. Legacy role entries and payroll values cannot authorize access.
- Leave signup and password handling with the account owner. Use separate operator and runtime database permissions before deployment. Record the database login and time for each change. Use individual operator identities. A shared login cannot attribute changes to an individual.
- A first publication must request a driving license if missing. Add driver access alongside passenger access inside the publication transaction. Preserve an existing license. No independent web route can grant driver access. The account rule and prompt are available for the future trip implementation.

## Alternatives and consequences

An HTTP promotion screen would delegate grants to existing admins. An operator command creating a fresh password account would bypass the normal signup and verification flow. Reusing V1 role rows would silently approve grants of unknown origin. We chose verified-account promotion and explicit approval instead.

Authenticated requests now depend on PostgreSQL, including public summary cache hits. Admin operations perform an extra indexed grant check. A grant can be revoked without waiting for JWT expiry. The development database owner can bypass SQL privileges, so the deployment identities and server access controls matter. Require operator MFA, restricted console access and reviewed access logs before deployment. Admin sign-in step-up authentication and recovery controls remain release considerations.
