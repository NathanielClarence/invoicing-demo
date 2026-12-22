package io.github.nathanielclarence.invoicing.audit.service;

import io.github.nathanielclarence.invoicing.audit.persistence.AuditEntry;
import io.github.nathanielclarence.invoicing.audit.repository.AuditEntryRepository;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceCreated;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDeleted;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceEvent;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatusChanged;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdated;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes one audit entry per invoice event, skipping an event it has already recorded. The event
 * publication registry may deliver an event again after a failure or restart; the unique event id
 * in the table backs up the check here if two deliveries race.
 */
@Component
public class AuditRecorder {

    private final AuditEntryRepository entries;

    AuditRecorder(AuditEntryRepository entries) {
        this.entries = entries;
    }

    @Transactional
    public void record(InvoiceEvent event) {
        if (entries.existsByEventId(event.eventId())) {
            return;
        }
        var action = switch (event) {
            case InvoiceCreated ignored -> "CREATED";
            case InvoiceUpdated ignored -> "UPDATED";
            case InvoiceStatusChanged ignored -> "STATUS_CHANGED";
            case InvoiceDeleted ignored -> "DELETED";
        };
        entries.save(new AuditEntry(event.eventId(), event.tenantId().value(), event.invoiceId().value(),
                event.invoiceNumber(), action, event.actorId(), event.actorUsername(), event.occurredAt(),
                event.changes()));
    }
}
