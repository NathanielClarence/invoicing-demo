package io.github.nathanielclarence.invoicing.invoice.dto;

/** One field of an invoice that changed, with its old and new values as text. Null means none. */
public record InvoiceChange(String field, String from, String to) {
}
