package io.github.nathanielclarence.invoicing.base.exceptions;

import java.util.UUID;

/** The customer doesn't exist in the current tenant. Thrown the same way for another tenant's customer. */
public class CustomerNotFoundException extends NotFoundException {

    public CustomerNotFoundException(UUID customerId) {
        super("Customer " + customerId + " not found");
    }
}
