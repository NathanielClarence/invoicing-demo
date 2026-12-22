-- audit module: append-only record of invoice changes, written from invoice events.
CREATE TABLE audit_entry
(
    id             UUID PRIMARY KEY,
    -- The event's own id. Unique, so an event delivered twice is recorded once.
    event_id       UUID        NOT NULL CONSTRAINT audit_entry_event_key UNIQUE,
    tenant_id      UUID        NOT NULL REFERENCES tenant (id),
    -- No foreign key to invoice: the trail outlives a deleted draft.
    invoice_id     UUID        NOT NULL,
    invoice_number TEXT        NOT NULL,
    action         TEXT        NOT NULL CHECK (action IN ('CREATED', 'UPDATED', 'STATUS_CHANGED', 'DELETED')),
    actor_id       UUID        NOT NULL,
    actor_username TEXT        NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL,
    changes        JSONB       NOT NULL
);
CREATE INDEX audit_entry_invoice_idx ON audit_entry (tenant_id, invoice_id, occurred_at);
