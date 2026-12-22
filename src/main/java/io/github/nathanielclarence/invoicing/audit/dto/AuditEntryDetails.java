package io.github.nathanielclarence.invoicing.audit.dto;

import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceChange;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import java.time.Instant;
import java.util.List;

/** One recorded change. Action is CREATED, UPDATED, STATUS_CHANGED or DELETED. */
public record AuditEntryDetails(
        InvoiceId invoiceId,
        String invoiceNumber,
        String action,
        String actorUsername,
        Instant occurredAt,
        List<InvoiceChange> changes) {
}
