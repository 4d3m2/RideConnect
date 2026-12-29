-- psql -X -f scripts/admin/admin-access.sql from the database host.
\set ON_ERROR_STOP on
\prompt 'Account UUID: ' account
\prompt 'Type GRANT or REVOKE to change access and invalidate sessions: ' action

BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL search_path = pg_catalog, public;

-- Exactly one eligible row is required. An empty result makes psql's gset fail.
-- Inactive accounts can still have access revoked.
SELECT id AS target, :'action' = 'GRANT' AS granting
FROM public.users
WHERE (inet_client_addr() IS NULL OR inet_client_addr() IN ('127.0.0.1'::inet, '::1'::inet))
  AND id = :'account'::uuid
  AND (:'action' = 'REVOKE' OR
       (:'action' = 'GRANT' AND verified AND profile_complete AND status = 'ACTIVE'))
FOR UPDATE
\gset

\if :granting
    INSERT INTO public.admin_grants (user_id) VALUES (:'target');
\else
    UPDATE public.admin_grants SET revoked_at = current_timestamp, revoked_by = session_user
    WHERE user_id = :'target' AND revoked_at IS NULL
    RETURNING id AS revoked_grant
    \gset
\endif

UPDATE public.refresh_tokens SET revoked = true, revoked_at = localtimestamp
WHERE user_id = :'target' AND NOT revoked;
UPDATE public.password_reset_tokens SET used = true, used_at = localtimestamp
WHERE user_id = :'target' AND NOT used;
COMMIT;
\echo Access changed. Sign in again.
