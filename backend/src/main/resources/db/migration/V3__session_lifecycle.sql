-- Treat each existing session as a separate device.
ALTER TABLE refresh_tokens ADD COLUMN family_id uuid NOT NULL DEFAULT gen_random_uuid();
CREATE UNIQUE INDEX one_current_session_per_family ON refresh_tokens(family_id) WHERE NOT revoked;

-- Cover operator suspensions and deletions even when no client makes a request
-- during the inactive period. Use the same lock order as admin-access.sql.
CREATE FUNCTION invalidate_account_tokens() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $$
BEGIN
    UPDATE public.refresh_tokens SET revoked = true, revoked_at = localtimestamp
        WHERE user_id = NEW.id AND NOT revoked;
    UPDATE public.password_reset_tokens SET used = true, used_at = localtimestamp
        WHERE user_id = NEW.id AND NOT used;
    RETURN NEW;
END;
$$;

CREATE TRIGGER invalidate_account_tokens
AFTER UPDATE OF status, verified, password ON users
FOR EACH ROW WHEN (NEW.status <> 'ACTIVE' OR NOT NEW.verified
                   OR OLD.password IS DISTINCT FROM NEW.password)
EXECUTE FUNCTION invalidate_account_tokens();
