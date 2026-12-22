package io.github.nathanielclarence.invoicing.invoice.dto;

import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published after every change to an invoice. Other modules may listen to these; the audit
 * trail is built from them.
 */
public sealed interface InvoiceEvent permits InvoiceCreated, InvoiceUpdated, InvoiceStatusChanged, InvoiceDeleted {

    /** Unique per event, so a listener can recognise an event delivered twice. */
    UUID eventId();

    TenantId tenantId();

    InvoiceId invoiceId();

    String invoiceNumber();

    UUID actorId();

    String actorUsername();

    Instant occurredAt();

    List<InvoiceChange> changes();
}
