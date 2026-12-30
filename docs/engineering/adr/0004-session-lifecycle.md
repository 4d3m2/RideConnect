# ADR 0004 · Serialize credential and session changes per account

Accepted locally on 2026-12-29 for Phase 3. See [ADR 0003](0003-account-access.md).

A read followed by an update can let two refreshes issue successors. Locking only the token leaves the operator script, reset requests and password sign-ins on separate timelines. A thrown authentication exception also rolls back defensive updates by default.

Use the same PostgreSQL account write lock for operator changes, credential checks, recovery and rotation. Read mutable tokens in a subsequent statement at READ COMMITTED. Recheck provider subject and active status when issuing a Google session. Whichever issuance commits first is covered by a subsequent revocation. A new credential check after a grant can establish a fresh session. Sessions already authenticated for a request cannot retroactively cancel work that has completed.

Assign one family UUID per sign-in. V3 gives legacy rows distinct families and enforces one unrevoked row per family. Flush the predecessor before inserting a successor. Logout ends that family even when rotation won after request authentication. Concurrent reuse is treated as replay and ends **all** account sessions, including the winner. A grace interval would let a stolen predecessor survive rotation. Clients must coordinate refreshes.

Commit expected denials after replay, hash mismatch or server expiry. Unexpected failures roll back rotation. A database trigger invalidates outstanding sessions and resets on password changes or deactivation, including direct operator suspensions. This adds writes and serializes password hashing for one account. Retain existing token cleanup. Apply V3 with old writers stopped, budget for the index and backfill, then start only compatible servers. Stop writes and roll forward on failure. Never restore invalidated credentials.
