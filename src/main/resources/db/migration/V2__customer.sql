-- customer module.
CREATE TABLE customer
(
    id              UUID PRIMARY KEY,
    tenant_id       UUID        NOT NULL REFERENCES tenant (id),
    name            TEXT        NOT NULL,
    email           TEXT,
    billing_address TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Lets other tables reference a customer together with its tenant, so the database itself
    -- refuses links between tenants.
    CONSTRAINT customer_tenant_id_key UNIQUE (tenant_id, id)
);
