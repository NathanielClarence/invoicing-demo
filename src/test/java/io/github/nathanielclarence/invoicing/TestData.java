package io.github.nathanielclarence.invoicing;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Rows inserted straight into the database, for module tests whose neighbouring modules are
 * replaced with mocks but whose tables still need the referenced rows to exist.
 */
public final class TestData {

    private TestData() {
    }

    public static TenantDetails insertTenant(JdbcTemplate jdbc) {
        var id = TenantId.random();
        var name = "Tenant " + id.value().toString().substring(0, 8);
        jdbc.update("insert into tenant (id, name, currency) values (?, ?, 'AUD')", id.value(), name);
        return new TenantDetails(id, name, "AUD");
    }

    public static CurrentUser userOf(TenantDetails tenant) {
        return new CurrentUser(UUID.randomUUID(), "user-" + UUID.randomUUID(), tenant.id());
    }

    public static CustomerDetails insertCustomer(JdbcTemplate jdbc, TenantId tenantId, String name) {
        var id = CustomerId.random();
        jdbc.update("insert into customer (id, tenant_id, name) values (?, ?, ?)", id.value(), tenantId.value(), name);
        return new CustomerDetails(id, name, null, null);
    }
}
