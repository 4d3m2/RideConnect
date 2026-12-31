-- psql -X -f scripts/admin/admin-access.sql from the database host.
\set ON_ERROR_STOP on
\prompt 'Account UUID: ' account
\prompt 'Type GRANT or REVOKE to change access and invalidate sessions: ' action
SELECT :'action' = 'GRANT' AS granting \gset
\set fingerprint ''
\if :granting
    \prompt 'Verified client leaf certificate SHA-256 (64 lowercase hex digits): ' fingerprint
\endif
BEGIN;
SET LOCAL lock_timeout = '5s';
SELECT public.change_admin_access(:'account'::uuid, :'action', :'fingerprint');
COMMIT;
\echo Access changed. Sign in again.
