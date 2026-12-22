package io.github.nathanielclarence.invoicing.invoice.dto;

import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InvoiceStatusChanged(
        UUID eventId,
        TenantId tenantId,
        InvoiceId invoiceId,
        String invoiceNumber,
        UUID actorId,
        String actorUsername,
        Instant occurredAt,
        InvoiceStatus from,
        InvoiceStatus to,
        List<InvoiceChange> changes) implements InvoiceEvent {
}
