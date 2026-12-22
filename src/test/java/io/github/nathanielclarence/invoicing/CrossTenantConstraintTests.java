package io.github.nathanielclarence.invoicing;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The last line of defence: even if application code tried, the database refuses rows that link
 * one tenant's data to another's. Uses plain JDBC on purpose, going around the application.
 */
@IntegrationTest
class CrossTenantConstraintTests {

    @Autowired JdbcTemplate jdbc;

    TenantDetails tenantA;
    TenantDetails tenantB;
    CustomerDetails customerA;

    @BeforeEach
    void setUp() {
        tenantA = TestData.insertTenant(jdbc);
        tenantB = TestData.insertTenant(jdbc);
        customerA = TestData.insertCustomer(jdbc, tenantA.id(), "Customer A");
    }

    private UUID insertInvoice(TenantDetails tenant, UUID customerId) {
        var id = UUID.randomUUID();
        var today = Date.valueOf(LocalDate.now());
        jdbc.update("""
                insert into invoice (id, tenant_id, customer_id, number, status, issue_date, due_date,
                                     currency, total, version)
                values (?, ?, ?, ?, 'DRAFT', ?, ?, 'AUD', 0, 0)
                """, id, tenant.id().value(), customerId, "INV-" + id, today, today);
        return id;
    }

    @Test
    void invoiceCannotReferenceAnotherTenantsCustomer() {
        assertThatThrownBy(() -> insertInvoice(tenantB, customerA.id().value()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("invoice_customer_fk");
    }

    @Test
    void lineItemCannotBelongToAnotherTenantsInvoice() {
        var invoiceA = insertInvoice(tenantA, customerA.id().value());

        assertThatThrownBy(() -> jdbc.update("""
                insert into invoice_line_item (id, tenant_id, invoice_id, position, description, quantity,
                                               unit_price, line_total)
                values (?, ?, ?, 0, 'Sneaky line', 1, 1, 1)
                """, UUID.randomUUID(), tenantB.id().value(), invoiceA))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("invoice_line_item_invoice_fk");
    }
}
