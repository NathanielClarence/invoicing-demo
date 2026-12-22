package io.github.nathanielclarence.invoicing.audit.web;

import io.github.nathanielclarence.invoicing.audit.AuditService;
import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit-entries")
class AuditController {

    private final AuditService audit;

    AuditController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    List<AuditEntryDetails> entries(@RequestParam UUID invoiceId) {
        return audit.entriesForInvoice(new InvoiceId(invoiceId));
    }
}
