package io.github.nathanielclarence.invoicing.invoice.repository;

import io.github.nathanielclarence.invoicing.invoice.persistence.Invoice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/**
 * Only tenant-scoped queries. Extends the plain {@link Repository} so there is no unscoped
 * {@code findById} or {@code findAll} to call by mistake.
 */
public interface InvoiceRepository extends Repository<Invoice, UUID> {

    Invoice saveAndFlush(Invoice invoice);

    void delete(Invoice invoice);

    Optional<Invoice> findByTenantIdAndId(UUID tenantId, UUID id);

    List<Invoice> findAllByTenantIdOrderByNumberAsc(UUID tenantId);
}
