package io.github.nathanielclarence.invoicing.base.exceptions;

import java.util.UUID;

/** The invoice doesn't exist in the current tenant. Thrown the same way for another tenant's invoice. */
public class InvoiceNotFoundException extends NotFoundException {

    public InvoiceNotFoundException(UUID invoiceId) {
        super("Invoice " + invoiceId + " not found");
    }
}
