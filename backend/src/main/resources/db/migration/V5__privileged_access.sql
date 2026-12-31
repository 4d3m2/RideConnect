-- Existing approvals lack proof of possession. Require independent re-enrollment.
UPDATE admin_grants SET revoked_at = current_timestamp, revoked_by = session_user
WHERE revoked_at IS NULL;
ALTER TABLE admin_grants ADD COLUMN certificate_sha256 text,
    ADD CONSTRAINT enrolled_admin CHECK (revoked_at IS NOT NULL OR
        (certificate_sha256 IS NOT NULL AND certificate_sha256 ~ '^[0-9a-f]{64}$'));
CREATE UNIQUE INDEX one_admin_per_certificate ON admin_grants(certificate_sha256)
    WHERE revoked_at IS NULL;

-- Grant only EXECUTE to individual operators. The owner supplies table privileges.
CREATE FUNCTION public.change_admin_access(target uuid, action text, fingerprint text)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER
SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF inet_client_addr() IS NOT NULL AND inet_client_addr() NOT IN ('127.0.0.1'::inet, '::1'::inet)
    THEN RAISE EXCEPTION 'Operator connection must be local'; END IF;

    PERFORM 1 FROM public.users
    WHERE id = target AND (action = 'REVOKE' OR
        (action = 'GRANT' AND verified AND profile_complete AND status = 'ACTIVE'
         AND auth_provider = 'LOCAL' AND password IS NOT NULL))
    FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Invalid account or action'; END IF;

    IF action = 'GRANT' THEN
        IF fingerprint IS NULL OR fingerprint !~ '^[0-9a-f]{64}$'
        THEN RAISE EXCEPTION 'Invalid certificate fingerprint'; END IF;
        INSERT INTO public.admin_grants(user_id, certificate_sha256, granted_by)
        VALUES (target, fingerprint, session_user);
    ELSE
        UPDATE public.admin_grants SET revoked_at = current_timestamp, revoked_by = session_user
        WHERE user_id = target AND revoked_at IS NULL;
        IF NOT FOUND THEN RAISE EXCEPTION 'No active grant'; END IF;
    END IF;

    UPDATE public.refresh_tokens SET revoked = true, revoked_at = localtimestamp
    WHERE user_id = target AND NOT revoked;
    UPDATE public.password_reset_tokens SET used = true, used_at = localtimestamp
    WHERE user_id = target AND NOT used;
END;
$$;
REVOKE ALL ON FUNCTION public.change_admin_access(uuid, text, text) FROM PUBLIC;
