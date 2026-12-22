package io.github.nathanielclarence.invoicing.invoice.dto;

import java.math.BigDecimal;

public record LineItemDetails(String description, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
}
