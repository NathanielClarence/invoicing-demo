package io.github.nathanielclarence.invoicing.invoice.repository;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands out invoice numbers in sequence per tenant. One upsert both creates the tenant's counter
 * and increments it; PostgreSQL holds the row lock until the invoice's transaction ends, so two
 * invoices raised at the same time can't get the same number.
 */
@Component
public class InvoiceNumbers {

    private final JdbcClient jdbc;

    public InvoiceNumbers(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String next(UUID tenantId) {
        long value = jdbc.sql("""
                        insert into invoice_number_counter (tenant_id, last_value) values (:tenantId, 1)
                        on conflict (tenant_id) do update set last_value = invoice_number_counter.last_value + 1
                        returning last_value
                        """)
                .param("tenantId", tenantId)
                .query(Long.class)
                .single();
        return "INV-%06d".formatted(value);
    }
}
