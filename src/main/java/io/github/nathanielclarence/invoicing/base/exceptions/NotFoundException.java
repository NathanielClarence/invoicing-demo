package io.github.nathanielclarence.invoicing.base.exceptions;

/**
 * Something doesn't exist in the current tenant. Returned as 404, which is also the answer for
 * another tenant's records, so responses never reveal what other tenants have.
 */
public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}
