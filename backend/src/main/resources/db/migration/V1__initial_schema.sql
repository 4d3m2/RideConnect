-- Baseline migration — matches rideconnect_db schema exactly as of project baseline.
-- Never runs against the existing database (baseline-on-migrate=true).
-- Runs against fresh databases (CI, new developers, staging).

-- ─────────────────────────────────────────────────────────────────
-- USERS
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE users (
    id                        UUID                        NOT NULL,
    address                   CHARACTER VARYING(255),
    auth_provider             CHARACTER VARYING(20)       NOT NULL,
    birth_date                DATE                        NOT NULL,
    cin                       CHARACTER VARYING(255)      NOT NULL,
    created_at                TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    email                     CHARACTER VARYING(255)      NOT NULL,
    lastname                  CHARACTER VARYING(100)      NOT NULL,
    license_number            CHARACTER VARYING(50),
    name                      CHARACTER VARYING(100)      NOT NULL,
    password                  CHARACTER VARYING(255),
    phone                     CHARACTER VARYING(20)       NOT NULL,
    photo                     CHARACTER VARYING(500),
    profile_complete          BOOLEAN                     NOT NULL,
    provider_id               CHARACTER VARYING(100),
    rating                    NUMERIC(3,2),
    salary                    NUMERIC(10,2),
    sex                       CHARACTER VARYING(255)      NOT NULL,
    status                    CHARACTER VARYING(20)       NOT NULL,
    updated_at                TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    verification_token_expiry TIMESTAMP(6) WITHOUT TIME ZONE,
    verification_token_hash   CHARACTER VARYING(64),
    verified                  BOOLEAN                     NOT NULL,

    CONSTRAINT users_pkey
        PRIMARY KEY (id),
    CONSTRAINT idx_user_email
        UNIQUE (email),
    CONSTRAINT ukka6m8ghsr7vna1ti6lftwww8o
        UNIQUE (cin),
    /*
     * Hibernate-generated check constraints — must match exactly.
     * These came directly from your pg_dump.
     * Do NOT rename them — Flyway validate checks constraint names too.
     */
    CONSTRAINT users_auth_provider_check
        CHECK (auth_provider IN ('LOCAL', 'GOOGLE', 'GITHUB')),
    CONSTRAINT users_sex_check
        CHECK (sex IN ('MALE', 'FEMALE', 'OTHER', 'NOT_SPECIFIED')),
    CONSTRAINT users_status_check
        CHECK (status IN ('ACTIVE', 'PENDING', 'DELETED', 'SUSPENDED', 'BANNED'))
);

-- ─────────────────────────────────────────────────────────────────
-- USER ROLES
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE user_roles (
    user_id UUID                   NOT NULL,
    role    CHARACTER VARYING(255) NOT NULL,

    CONSTRAINT user_roles_pkey
        PRIMARY KEY (user_id, role),
    CONSTRAINT user_roles_role_check
        CHECK (role IN ('ROLE_ADMIN', 'ROLE_DRIVER', 'ROLE_PASSENGER')),
    CONSTRAINT fkhfh9dx7w3ubf1co1vdev94g3f
        FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ─────────────────────────────────────────────────────────────────
-- REFRESH TOKENS
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE refresh_tokens (
    id         UUID                           NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    revoked    BOOLEAN                        NOT NULL,
    revoked_at TIMESTAMP(6) WITHOUT TIME ZONE,
    token_hash CHARACTER VARYING(64)          NOT NULL,
    token_id   CHARACTER VARYING(36)          NOT NULL,
    user_id    UUID                           NOT NULL,

    CONSTRAINT refresh_tokens_pkey
        PRIMARY KEY (id),
    CONSTRAINT idx_refresh_token_token_id
        UNIQUE (token_id),
    CONSTRAINT uko2mlirhldriil2y7krapq4frt
        UNIQUE (token_hash),
    CONSTRAINT fk1lih5y2npsf8u5o3vhdb9y0os
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_refresh_token_user_id
    ON refresh_tokens(user_id);

CREATE INDEX idx_refresh_token_expries_at    -- note: typo from Hibernate, keep as-is
    ON refresh_tokens(expires_at);

-- ─────────────────────────────────────────────────────────────────
-- PASSWORD RESET TOKENS
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE password_reset_tokens (
    id         UUID                           NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    token_hash CHARACTER VARYING(64)          NOT NULL,
    used       BOOLEAN                        NOT NULL,
    used_at    TIMESTAMP(6) WITHOUT TIME ZONE,
    user_id    UUID                           NOT NULL,

    CONSTRAINT password_reset_tokens_pkey
        PRIMARY KEY (id),
    CONSTRAINT idx_prt_token_hash
        UNIQUE (token_hash),
    CONSTRAINT fkk3ndxg5xp6v7wd4gjyusp15gq
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_prt_user_id
    ON password_reset_tokens(user_id);

CREATE INDEX idx_prt_expires_at
    ON password_reset_tokens(expires_at);