package io.github.nathanielclarence.invoicing.audit;

import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import java.util.List;

public interface AuditService {

    /**
     * The audit trail of an invoice in the current tenant, oldest first. Empty for an invoice
     * that doesn't exist or belongs to another tenant.
     */
    List<AuditEntryDetails> entriesForInvoice(InvoiceId invoiceId);
}
