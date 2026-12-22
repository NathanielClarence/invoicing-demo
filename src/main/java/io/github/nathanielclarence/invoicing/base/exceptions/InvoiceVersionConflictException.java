package io.github.nathanielclarence.invoicing.base.exceptions;

import java.util.UUID;

/** The invoice changed since the caller read it. */
public class InvoiceVersionConflictException extends ConflictException {

    public InvoiceVersionConflictException(UUID invoiceId) {
        super("Invoice " + invoiceId + " was changed by someone else; read it again and retry");
    }
}
