-- invoice module.
CREATE TABLE invoice_number_counter
(
    tenant_id  UUID PRIMARY KEY REFERENCES tenant (id),
    last_value BIGINT NOT NULL
);

CREATE TABLE invoice
(
    id          UUID PRIMARY KEY,
    tenant_id   UUID           NOT NULL REFERENCES tenant (id),
    customer_id UUID           NOT NULL,
    number      TEXT           NOT NULL,
    status      TEXT           NOT NULL CHECK (status IN ('DRAFT', 'SENT', 'OVERDUE', 'PAID')),
    issue_date  DATE           NOT NULL,
    due_date    DATE           NOT NULL,
    paid_date   DATE,
    currency    TEXT           NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    total       NUMERIC(14, 2) NOT NULL,
    version     BIGINT         NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT invoice_tenant_id_key UNIQUE (tenant_id, id),
    CONSTRAINT invoice_tenant_number_key UNIQUE (tenant_id, number),
    -- The customer must belong to the same tenant as the invoice.
    CONSTRAINT invoice_customer_fk FOREIGN KEY (tenant_id, customer_id) REFERENCES customer (tenant_id, id),
    CONSTRAINT invoice_due_after_issue CHECK (due_date >= issue_date)
);
CREATE INDEX invoice_customer_idx ON invoice (tenant_id, customer_id);

CREATE TABLE invoice_line_item
(
    id          UUID PRIMARY KEY,
    tenant_id   UUID           NOT NULL,
    invoice_id  UUID           NOT NULL,
    position    INT            NOT NULL,
    description TEXT           NOT NULL,
    quantity    NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
    unit_price  NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    line_total  NUMERIC(14, 2) NOT NULL,
    -- The line must belong to an invoice of the same tenant.
    CONSTRAINT invoice_line_item_invoice_fk FOREIGN KEY (tenant_id, invoice_id)
        REFERENCES invoice (tenant_id, id) ON DELETE CASCADE
);
CREATE INDEX invoice_line_item_invoice_idx ON invoice_line_item (invoice_id);
