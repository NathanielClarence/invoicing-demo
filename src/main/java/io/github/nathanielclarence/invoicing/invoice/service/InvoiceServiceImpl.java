package io.github.nathanielclarence.invoicing.invoice.service;

import io.github.nathanielclarence.invoicing.customer.CustomerService;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceNotFoundException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceVersionConflictException;
import io.github.nathanielclarence.invoicing.invoice.InvoiceService;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceChange;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceCreated;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDeleted;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatusChanged;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdated;
import io.github.nathanielclarence.invoicing.invoice.dto.LineItemDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import io.github.nathanielclarence.invoicing.invoice.persistence.Invoice;
import io.github.nathanielclarence.invoicing.invoice.repository.InvoiceNumbers;
import io.github.nathanielclarence.invoicing.invoice.repository.InvoiceRepository;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoices;
    private final InvoiceNumbers numbers;
    private final TenantService tenants;
    private final CustomerService customers;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    InvoiceServiceImpl(InvoiceRepository invoices, InvoiceNumbers numbers, TenantService tenants,
            CustomerService customers, ApplicationEventPublisher events, Clock invoiceClock) {
        this.invoices = invoices;
        this.numbers = numbers;
        this.tenants = tenants;
        this.customers = customers;
        this.events = events;
        this.clock = invoiceClock;
    }

    @Override
    @Transactional
    public InvoiceDetails createDraft(NewInvoice request) {
        var tenant = tenants.currentTenant();
        // Throws CustomerNotFoundException for a customer outside the current tenant.
        var customer = customers.get(request.customerId());
        var invoice = Invoice.draft(tenant.id().value(), customer.id().value(), numbers.next(tenant.id().value()),
                tenant.currency(), request.issueDate(), request.dueDate(), request.lines());
        invoice = invoices.saveAndFlush(invoice);

        var changes = new ArrayList<InvoiceChange>();
        changes.add(new InvoiceChange("customer", null, customer.name()));
        changes.addAll(diff(null, invoice));
        publish(invoice, changes, Kind.CREATED);
        return toDetails(invoice);
    }

    @Override
    @Transactional
    public InvoiceDetails updateDraft(InvoiceId id, InvoiceUpdate update) {
        var invoice = find(id);
        if (invoice.version() != update.expectedVersion()) {
            throw new InvoiceVersionConflictException(id.value());
        }
        var before = Snapshot.of(invoice);
        invoice.updateDraft(update.issueDate(), update.dueDate(), update.lines());
        save(invoice, id);
        publish(invoice, diff(before, invoice), Kind.UPDATED);
        return toDetails(invoice);
    }

    @Override
    @Transactional
    public void deleteDraft(InvoiceId id) {
        var invoice = find(id);
        invoice.checkCanDelete();
        invoices.delete(invoice);
        publish(invoice, List.of(new InvoiceChange("status", invoice.status().name(), null)), Kind.DELETED);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceDetails get(InvoiceId id) {
        return toDetails(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDetails> list() {
        return invoices.findAllByTenantIdOrderByNumberAsc(tenants.currentTenant().id().value()).stream()
                .map(InvoiceServiceImpl::toDetails)
                .toList();
    }

    @Override
    @Transactional
    public InvoiceDetails send(InvoiceId id) {
        return changeStatus(id, Invoice::send);
    }

    @Override
    @Transactional
    public InvoiceDetails markOverdue(InvoiceId id) {
        return changeStatus(id, invoice -> invoice.markOverdue(today()));
    }

    @Override
    @Transactional
    public InvoiceDetails markPaid(InvoiceId id) {
        return changeStatus(id, invoice -> invoice.markPaid(today()));
    }

    private InvoiceDetails changeStatus(InvoiceId id, Consumer<Invoice> transition) {
        var invoice = find(id);
        var before = Snapshot.of(invoice);
        transition.accept(invoice);
        save(invoice, id);

        var user = tenants.currentUser();
        var changes = diff(before, invoice);
        events.publishEvent(new InvoiceStatusChanged(UUID.randomUUID(), user.tenantId(), id, invoice.number(),
                user.userId(), user.username(), now(), before.status(), invoice.status(), changes));
        return toDetails(invoice);
    }

    private Invoice find(InvoiceId id) {
        return invoices.findByTenantIdAndId(tenants.currentTenant().id().value(), id.value())
                .orElseThrow(() -> new InvoiceNotFoundException(id.value()));
    }

    /** Flushes so the response carries the new version and a concurrent change is caught here. */
    private void save(Invoice invoice, InvoiceId id) {
        try {
            invoices.saveAndFlush(invoice);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new InvoiceVersionConflictException(id.value());
        }
    }

    private enum Kind { CREATED, UPDATED, DELETED }

    private void publish(Invoice invoice, List<InvoiceChange> changes, Kind kind) {
        var user = tenants.currentUser();
        var id = new InvoiceId(invoice.id());
        var eventId = UUID.randomUUID();
        events.publishEvent(switch (kind) {
            case CREATED -> new InvoiceCreated(eventId, user.tenantId(), id, invoice.number(), user.userId(),
                    user.username(), now(), changes);
            case UPDATED -> new InvoiceUpdated(eventId, user.tenantId(), id, invoice.number(), user.userId(),
                    user.username(), now(), changes);
            case DELETED -> new InvoiceDeleted(eventId, user.tenantId(), id, invoice.number(), user.userId(),
                    user.username(), now(), changes);
        });
    }

    /** The fields an audit reader cares about, before a change. */
    private record Snapshot(InvoiceStatus status, String issueDate, String dueDate, String paidDate, String total,
            String lines) {

        static Snapshot of(Invoice invoice) {
            return new Snapshot(invoice.status(), text(invoice.issueDate()), text(invoice.dueDate()),
                    text(invoice.paidDate()), invoice.total().toPlainString(),
                    String.valueOf(invoice.lines().size()));
        }
    }

    private static List<InvoiceChange> diff(Snapshot before, Invoice invoice) {
        var after = Snapshot.of(invoice);
        var changes = new ArrayList<InvoiceChange>();
        addIfChanged(changes, "status", before == null ? null : before.status().name(), after.status().name());
        addIfChanged(changes, "issueDate", before == null ? null : before.issueDate(), after.issueDate());
        addIfChanged(changes, "dueDate", before == null ? null : before.dueDate(), after.dueDate());
        addIfChanged(changes, "paidDate", before == null ? null : before.paidDate(), after.paidDate());
        addIfChanged(changes, "total", before == null ? null : before.total(), after.total());
        addIfChanged(changes, "lineCount", before == null ? null : before.lines(), after.lines());
        return changes;
    }

    private static void addIfChanged(List<InvoiceChange> changes, String field, String from, String to) {
        if (!Objects.equals(from, to)) {
            changes.add(new InvoiceChange(field, from, to));
        }
    }

    private static String text(LocalDate date) {
        return date == null ? null : date.toString();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private java.time.Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private static InvoiceDetails toDetails(Invoice invoice) {
        var lines = invoice.lines().stream()
                .map(line -> new LineItemDetails(line.description(), line.quantity(), line.unitPrice(), line.lineTotal()))
                .toList();
        return new InvoiceDetails(new InvoiceId(invoice.id()), invoice.number(), new CustomerId(invoice.customerId()),
                invoice.status(), invoice.issueDate(), invoice.dueDate(), invoice.paidDate(), invoice.currency(),
                lines, invoice.total(), invoice.version());
    }
}
