CREATE TABLE mail_outbox (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id) DEFERRABLE INITIALLY DEFERRED,
    channel text NOT NULL,
    kind text NOT NULL CHECK (kind IN ('VERIFICATION','PASSWORD_RESET')),
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    available_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    lease uuid,
    dead boolean NOT NULL DEFAULT false
);
CREATE INDEX mail_ready ON mail_outbox(channel,available_at) WHERE NOT dead;
CREATE INDEX mail_expiry ON mail_outbox(expires_at);
CREATE INDEX mail_account ON mail_outbox(user_id);
