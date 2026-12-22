package io.github.nathanielclarence.invoicing.invoice.dto;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** A draft invoice to raise for a customer of the current tenant. */
public record NewInvoice(
        @NotNull CustomerId customerId,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate dueDate,
        @NotNull @Size(max = 200) List<@Valid @NotNull NewLineItem> lines) {

    @AssertTrue(message = "due date must not be before the issue date")
    public boolean isDueDateOnOrAfterIssueDate() {
        return issueDate == null || dueDate == null || !dueDate.isBefore(issueDate);
    }
}
