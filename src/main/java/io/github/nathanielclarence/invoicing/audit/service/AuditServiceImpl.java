package io.github.nathanielclarence.invoicing.audit.service;

import io.github.nathanielclarence.invoicing.audit.AuditService;
import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.audit.persistence.AuditEntry;
import io.github.nathanielclarence.invoicing.audit.repository.AuditEntryRepository;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuditServiceImpl implements AuditService {

    private final AuditEntryRepository entries;
    private final TenantService tenants;

    AuditServiceImpl(AuditEntryRepository entries, TenantService tenants) {
        this.entries = entries;
        this.tenants = tenants;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditEntryDetails> entriesForInvoice(InvoiceId invoiceId) {
        var tenantId = tenants.currentTenant().id().value();
        return entries.findAllByTenantIdAndInvoiceIdOrderByOccurredAtAscIdAsc(tenantId, invoiceId.value()).stream()
                .map(AuditEntry::toDetails)
                .toList();
    }
}
