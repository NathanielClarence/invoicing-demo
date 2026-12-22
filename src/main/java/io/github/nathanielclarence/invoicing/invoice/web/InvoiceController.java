package io.github.nathanielclarence.invoicing.invoice.web;

import io.github.nathanielclarence.invoicing.invoice.InvoiceService;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/invoices")
class InvoiceController {

    private final InvoiceService invoices;

    InvoiceController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @GetMapping
    List<InvoiceDetails> list() {
        return invoices.list();
    }

    @GetMapping("/{id}")
    InvoiceDetails get(@PathVariable UUID id) {
        return invoices.get(new InvoiceId(id));
    }

    @PostMapping
    ResponseEntity<InvoiceDetails> create(@Valid @RequestBody NewInvoice invoice) {
        var created = invoices.createDraft(invoice);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    InvoiceDetails update(@PathVariable UUID id, @Valid @RequestBody InvoiceUpdate update) {
        return invoices.updateDraft(new InvoiceId(id), update);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable UUID id) {
        invoices.deleteDraft(new InvoiceId(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/send")
    InvoiceDetails send(@PathVariable UUID id) {
        return invoices.send(new InvoiceId(id));
    }

    @PostMapping("/{id}/mark-overdue")
    InvoiceDetails markOverdue(@PathVariable UUID id) {
        return invoices.markOverdue(new InvoiceId(id));
    }

    @PostMapping("/{id}/mark-paid")
    InvoiceDetails markPaid(@PathVariable UUID id) {
        return invoices.markPaid(new InvoiceId(id));
    }
}
