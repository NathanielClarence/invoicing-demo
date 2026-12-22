package io.github.nathanielclarence.invoicing.invoice.persistence;

import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceStateException;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.NewLineItem;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** An invoice and its line items. Holds the status rules and the totals. */
@Entity
@Table(name = "invoice")
public class Invoice {

    @Id
    private UUID id;

    @Column(name = "tenant_id", updatable = false)
    private UUID tenantId;

    @Column(name = "customer_id", updatable = false)
    private UUID customerId;

    @Column(updatable = false)
    private String number;

    @Enumerated(EnumType.STRING)
    private InvoiceStatus status;

    @Column(name = "issue_date")
    private LocalDate issueDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "paid_date")
    private LocalDate paidDate;

    @Column(updatable = false)
    private String currency;

    private BigDecimal total;

    /** Null until first saved, which tells Spring Data to persist rather than merge. */
    @Version
    private Long version;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "invoice_id", nullable = false, updatable = false)
    @OrderBy("position")
    private List<LineItem> lines = new ArrayList<>();

    protected Invoice() {
    }

    private Invoice(UUID tenantId, UUID customerId, String number, String currency) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.customerId = customerId;
        this.number = number;
        this.currency = currency;
        this.status = InvoiceStatus.DRAFT;
    }

    public static Invoice draft(UUID tenantId, UUID customerId, String number, String currency,
            LocalDate issueDate, LocalDate dueDate, List<NewLineItem> lines) {
        var invoice = new Invoice(tenantId, customerId, number, currency);
        invoice.setDetails(issueDate, dueDate, lines);
        return invoice;
    }

    public void updateDraft(LocalDate issueDate, LocalDate dueDate, List<NewLineItem> lines) {
        requireStatus("edit", InvoiceStatus.DRAFT);
        setDetails(issueDate, dueDate, lines);
    }

    /** @throws InvoiceStateException unless a draft */
    public void checkCanDelete() {
        requireStatus("delete", InvoiceStatus.DRAFT);
    }

    public void send() {
        requireStatus("send", InvoiceStatus.DRAFT);
        if (lines.isEmpty()) {
            throw new InvoiceStateException("Invoice " + number + " has no line items to send");
        }
        status = InvoiceStatus.SENT;
    }

    public void markOverdue(LocalDate today) {
        requireStatus("mark overdue", InvoiceStatus.SENT);
        if (!today.isAfter(dueDate)) {
            throw new InvoiceStateException("Invoice " + number + " is not due until " + dueDate);
        }
        status = InvoiceStatus.OVERDUE;
    }

    public void markPaid(LocalDate today) {
        requireStatus("mark paid", InvoiceStatus.SENT, InvoiceStatus.OVERDUE);
        status = InvoiceStatus.PAID;
        paidDate = today;
    }

    private void setDetails(LocalDate issueDate, LocalDate dueDate, List<NewLineItem> newLines) {
        if (dueDate.isBefore(issueDate)) {
            throw new IllegalArgumentException("Due date " + dueDate + " is before issue date " + issueDate);
        }
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.lines.clear();
        for (int i = 0; i < newLines.size(); i++) {
            var line = newLines.get(i);
            this.lines.add(new LineItem(tenantId, i, line.description(), line.quantity(), line.unitPrice()));
        }
        this.total = lines.stream().map(LineItem::lineTotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private void requireStatus(String action, InvoiceStatus... allowed) {
        for (var candidate : allowed) {
            if (status == candidate) {
                return;
            }
        }
        throw new InvoiceStateException("Cannot " + action + " invoice " + number + " while it is " + status);
    }

    public UUID id() {
        return id;
    }

    public UUID tenantId() {
        return tenantId;
    }

    public UUID customerId() {
        return customerId;
    }

    public String number() {
        return number;
    }

    public InvoiceStatus status() {
        return status;
    }

    public LocalDate issueDate() {
        return issueDate;
    }

    public LocalDate dueDate() {
        return dueDate;
    }

    public LocalDate paidDate() {
        return paidDate;
    }

    public String currency() {
        return currency;
    }

    public long version() {
        return version == null ? 0 : version;
    }

    public List<LineItem> lines() {
        return Collections.unmodifiableList(lines);
    }

    public BigDecimal total() {
        return total;
    }
}
