package io.github.nathanielclarence.invoicing.audit.service;

import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Runs after the invoice change commits, in its own transaction. The event publication registry
 * stores each publication with the invoice change, so a failed or interrupted write is retried
 * rather than lost.
 */
@Component
class InvoiceAuditListener {

    private final AuditRecorder recorder;

    InvoiceAuditListener(AuditRecorder recorder) {
        this.recorder = recorder;
    }

    @ApplicationModuleListener
    void on(InvoiceEvent event) {
        recorder.record(event);
    }
}
