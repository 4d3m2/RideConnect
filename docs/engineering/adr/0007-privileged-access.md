# ADR 0007 · Bind administrator access to a second factor

Proposed locally on 2026-12-31 for Phase 3.5. Amends [ADR 0003](0003-account-access.md) and [ADR 0004](0004-session-lifecycle.md).

## Decision

A personnel decision and a new password session alone left an open grant usable after inbox recovery. Require an active, verified local password account, an operator grant and a TLS client key on every privileged request. The TLS connector authenticates possession. UserSecurity checks validity and matches the SHA-256 digest of the DER leaf against the current grant. Request headers never establish possession. An ordinary session can still use ordinary features. Google stays unprivileged because this client does not verify authentication strength or recentness.

The [V5 migration](../../../backend/src/main/resources/db/migration/V5__privileged_access.sql) retires incomplete approvals. A restricted function locks the account, changes the grant, records the original login and invalidates sessions and recovery links together. Operators can execute it without direct table access. Live grants suppress reset issuance and redemption under the same account lock. Revoke before recovery and independently verify identity before a fresh enrollment. Follow the [operator guide](../../../LOCAL_DEVELOPMENT.md#administrator-access).

We considered email codes and trusting forwarded identity headers. Email is already the recovery channel. Forwarded identity would introduce a second trust protocol and a proxy configuration dependency. Direct mTLS costs certificate issuance, trust and revocation management. The application denies privileged access on plaintext or TLS-terminated proxy connections without the enrolled peer. Keep privileges unavailable where the certificate lifecycle cannot be supported.

## Compatibility and recovery

Stop old writers before V5. Budget for locks and review open grants privately before migration. Keep historical records. Start restricted runtimes with migration disabled. Rotate credentials on suspected exposure. If rollout fails, keep old servers offline, correct configuration or migrate forward. Re-enroll through the new procedure. Restoring pre-V5 authorization or replaying old grants would bypass the second factor.

The server now bounds a device family by the first stored expiry, normally seven days. Existing families inherit their current stored deadline. Cookie and JWT lifetimes can exceed the remaining database window. New password writes use versioned Spring PBKDF2-HMAC-SHA256 with a random 16-byte salt and 600,000 iterations. This supports long Unicode passphrases using the existing JDK and Spring dependencies. Legacy bcrypt remains readable until reset or change. Older servers cannot verify the new format. Benchmark the cost and limit concurrency at ingress before release. See [OWASP password storage guidance](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) and [PostgreSQL definer function guidance](https://www.postgresql.org/docs/16/sql-createfunction.html#SQL-CREATEFUNCTION-SECURITY).
