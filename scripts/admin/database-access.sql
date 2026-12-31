-- Run as migration owner after V5 with psql -X -v web=... -v operator=...
-- Use distinct, pre-created unprivileged roles with no inherited rights.
\set ON_ERROR_STOP on
BEGIN;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO :"web", :"operator";
GRANT SELECT, INSERT, UPDATE ON users TO :"web";
GRANT SELECT, INSERT, DELETE ON user_roles TO :"web";
GRANT SELECT, INSERT, UPDATE, DELETE ON refresh_tokens, password_reset_tokens, mail_outbox TO :"web";
GRANT SELECT ON admin_grants TO :"web";
GRANT EXECUTE ON FUNCTION public.change_admin_access(uuid, text, text) TO :"operator";
COMMIT;
