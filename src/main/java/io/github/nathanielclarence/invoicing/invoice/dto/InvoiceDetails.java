package io.github.nathanielclarence.invoicing.invoice.dto;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceDetails(
        InvoiceId id,
        String number,
        CustomerId customerId,
        InvoiceStatus status,
        LocalDate issueDate,
        LocalDate dueDate,
        LocalDate paidDate,
        String currency,
        List<LineItemDetails> lines,
        BigDecimal total,
        long version) {
}
