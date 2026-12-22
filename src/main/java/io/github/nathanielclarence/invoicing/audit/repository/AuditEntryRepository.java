package io.github.nathanielclarence.invoicing.audit.repository;

import io.github.nathanielclarence.invoicing.audit.persistence.AuditEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Insert and tenant-scoped reads only. There is no update or delete. */
public interface AuditEntryRepository extends Repository<AuditEntry, UUID> {

    AuditEntry save(AuditEntry entry);

    boolean existsByEventId(UUID eventId);

    List<AuditEntry> findAllByTenantIdAndInvoiceIdOrderByOccurredAtAscIdAsc(UUID tenantId, UUID invoiceId);
}
