package io.github.nathanielclarence.invoicing.invoice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * New details for a draft invoice. Replaces all line items. {@code expectedVersion} is the
 * version the caller last read; if the invoice has changed since, the update is a conflict.
 */
public record InvoiceUpdate(
        @NotNull LocalDate issueDate,
        @NotNull LocalDate dueDate,
        @NotNull @Size(max = 200) List<@Valid @NotNull NewLineItem> lines,
        @NotNull Long expectedVersion) {

    @AssertTrue(message = "due date must not be before the issue date")
    public boolean isDueDateOnOrAfterIssueDate() {
        return issueDate == null || dueDate == null || !dueDate.isBefore(issueDate);
    }
}
