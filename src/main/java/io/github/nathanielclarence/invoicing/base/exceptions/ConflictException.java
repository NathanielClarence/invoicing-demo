package io.github.nathanielclarence.invoicing.base.exceptions;

/** The request clashes with the current state of the data. Returned as 409. */
public abstract class ConflictException extends RuntimeException {

    protected ConflictException(String message) {
        super(message);
    }
}
