package io.github.nathanielclarence.invoicing.base.exceptions;

/** The change isn't allowed in the invoice's current status. */
public class InvoiceStateException extends ConflictException {

    public InvoiceStateException(String message) {
        super(message);
    }
}
