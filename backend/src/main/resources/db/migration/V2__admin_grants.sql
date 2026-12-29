-- Deliberately empty on upgrade. V1 role assignments have no trustworthy provenance.
CREATE TABLE admin_grants (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id),
    granted_at timestamptz NOT NULL DEFAULT current_timestamp,
    granted_by name NOT NULL DEFAULT session_user,
    revoked_at timestamptz,
    revoked_by name,
    CHECK ((revoked_at IS NULL) = (revoked_by IS NULL))
);
CREATE UNIQUE INDEX one_active_admin_grant ON admin_grants(user_id) WHERE revoked_at IS NULL;
REVOKE ALL ON admin_grants FROM PUBLIC;
