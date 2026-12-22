package io.github.nathanielclarence.invoicing.customer.dto;

public record CustomerDetails(CustomerId id, String name, String email, String billingAddress) {
}
