package io.github.nathanielclarence.invoicing.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A user to add to a tenant. Usernames are unique across all tenants because they are the login. */
public record NewUser(@NotBlank @Size(max = 100) String username, @NotBlank @Size(min = 8, max = 72) String password) {

    @Override
    public String toString() {
        return "NewUser[username=" + username + "]";
    }
}
