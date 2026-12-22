package io.github.nathanielclarence.invoicing.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A business to register. Currency is an ISO 4217 code such as AUD. */
public record NewTenant(@NotBlank @Size(max = 200) String name, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {

    public NewTenant(String name) {
        this(name, "AUD");
    }
}
