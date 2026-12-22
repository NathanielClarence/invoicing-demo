package io.github.nathanielclarence.invoicing.invoice;

import io.github.nathanielclarence.invoicing.base.exceptions.CustomerNotFoundException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceNotFoundException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceStateException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceVersionConflictException;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import java.util.List;

/**
 * Invoices of the signed-in user's tenant. Every method throws {@link InvoiceNotFoundException}
 * for an invoice outside the current tenant.
 */
public interface InvoiceService {

    /** @throws CustomerNotFoundException if the customer isn't in the current tenant */
    InvoiceDetails createDraft(NewInvoice invoice);

    /**
     * @throws InvoiceStateException if the invoice isn't a draft
     * @throws InvoiceVersionConflictException if the invoice changed since {@code expectedVersion}
     */
    InvoiceDetails updateDraft(InvoiceId id, InvoiceUpdate update);

    /** @throws InvoiceStateException if the invoice isn't a draft */
    void deleteDraft(InvoiceId id);

    InvoiceDetails get(InvoiceId id);

    List<InvoiceDetails> list();

    /** Draft to sent. @throws InvoiceStateException if not a draft or it has no line items */
    InvoiceDetails send(InvoiceId id);

    /** Sent to overdue. @throws InvoiceStateException if not sent or not yet past its due date */
    InvoiceDetails markOverdue(InvoiceId id);

    /** Sent or overdue to paid, recording today as the paid date. @throws InvoiceStateException otherwise */
    InvoiceDetails markPaid(InvoiceId id);
}
