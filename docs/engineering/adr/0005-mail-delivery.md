# ADR 0005 · Commit mail with the account

Accepted locally on 2026-12-29 for Phase 3. [Worker contract](../../../backend/src/main/java/com/example/RideConnect/docs/EMAIL.md).

A Redis push before commit can send rolled-back mail. An after-commit push can lose work on interruption. A destructive pop loses work on worker failure. Use a PostgreSQL outbox and a two-minute lease instead. SMTP has no atomic commit with PostgreSQL. We allow duplicate delivery after an uncertain acknowledgement and bound the attempts. Messages are useful only while their original single-use proof is valid. There is no inbox or exactly-once guarantee.

V4 stores job and account identifiers, channel, kind and retry metadata. HMAC-SHA256 with a separate mail secret reconstructs the same proof from type, account and random job UUID. Only its digest is on the account or reset row. Workers load current recipient data and compare live token state before delivery. Never enable address edits without invalidating pending proofs. Use UTC on all writers for the legacy timestamp columns. A worker with a different key cannot deliver pending links. Drain before planned key rotation, coordinate all processes and reissue affected links on key loss. Pending signup recovery after expiration requires operator assistance pending a resend flow.

## Rollout and recovery

Stop old writers and workers. The application is undeployed. Keep legacy Redis lists isolated, restrict access and retire them under operator approval. Never replay legacy payloads into SMTP. Migrate forward, set an independent random MAIL_TOKEN_SECRET shared by web and workers and deploy both API and frontend. Local Mailpit and SMTP use separate channels. Disable the worker if delivery is unhealthy. Preserve V4 and recover forward with the same key and channel. Reverting to destructive pops risks lost or duplicate messages.

Inspect counts by channel, kind and dead flag, plus the oldest due time. After fixing the provider, use a restricted operator connection to requeue one reviewed dead job with psql variables for the selected channel and UUID. Confirm exactly one affected row. No HTTP replay route is exposed.

```sql
UPDATE mail_outbox SET attempts=0, dead=false, available_at=now(), lease=null
WHERE id=:'job_id'::uuid AND channel=:'channel' AND dead AND expires_at>now();
```

The worker checks validity again. Replay cannot extend expiry or undo use, password changes or grant invalidation. Expired rows are purged on polling, including other channels. Monitor worker uptime and run the same expiry purge during extended outages.
