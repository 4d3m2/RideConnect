# Account mail

See [ADR 0005](../../../../../../../../docs/engineering/adr/0005-mail-delivery.md) for rollout, key handling and replay. The [outbox](../infrastructure/queue/MailOutbox.java) shares the transaction with signup or recovery. A failed insert aborts the account change. Jobs become visible after commit.

The scheduled worker polls every three seconds. Each claim commits independently with SKIP LOCKED and a fresh lease ID. A lost claim becomes available after two minutes. Delivery uses bounded SMTP connection, read and write timeouts. Completion deletes the matching lease. Failure waits 30 seconds and allows three retries by default. An exhausted job becomes dead. A stalled worker cannot acknowledge a later claim. Never log message bodies, provider exceptions, recipient details or proofs.

Verification expires in 24 hours and reset in one hour. Links carry the proof in the URL fragment. The frontend sends JSON to POST /api/v1/auth/verify-email or /reset-password. Keep request bodies out of logs and disable link rewriting. Older query links need reissue. The test profile disables scheduling. [MailOutboxIT](../../../../../../test/java/com/example/RideConnect/MailOutboxIT.java) uses a fake sender.
