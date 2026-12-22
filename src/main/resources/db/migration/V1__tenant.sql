-- tenant module: one row per business, and the users who sign in to it.
CREATE TABLE tenant
(
    id         UUID PRIMARY KEY,
    name       TEXT        NOT NULL,
    currency   TEXT        NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE tenant_user
(
    id            UUID PRIMARY KEY,
    tenant_id     UUID        NOT NULL REFERENCES tenant (id),
    -- Usernames are the login, so they are unique across all tenants.
    username      TEXT        NOT NULL CONSTRAINT tenant_user_username_key UNIQUE,
    password_hash TEXT        NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX tenant_user_tenant_idx ON tenant_user (tenant_id);
