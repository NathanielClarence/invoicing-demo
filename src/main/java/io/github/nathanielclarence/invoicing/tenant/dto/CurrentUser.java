package io.github.nathanielclarence.invoicing.tenant.dto;

import java.util.UUID;

/** The signed-in user and the tenant they belong to. */
public record CurrentUser(UUID userId, String username, TenantId tenantId) {
}
