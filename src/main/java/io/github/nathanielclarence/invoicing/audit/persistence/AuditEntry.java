package io.github.nathanielclarence.invoicing.audit.persistence;

import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceChange;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One recorded invoice change. Insert-only: Hibernate never updates it. */
@Entity
@Immutable
@Table(name = "audit_entry")
public class AuditEntry {

    @Id
    private UUID id;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "invoice_id")
    private UUID invoiceId;

    @Column(name = "invoice_number")
    private String invoiceNumber;

    private String action;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "actor_username")
    private String actorUsername;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<InvoiceChange> changes;

    protected AuditEntry() {
    }

    public AuditEntry(UUID eventId, UUID tenantId, UUID invoiceId, String invoiceNumber, String action, UUID actorId,
            String actorUsername, Instant occurredAt, List<InvoiceChange> changes) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.tenantId = tenantId;
        this.invoiceId = invoiceId;
        this.invoiceNumber = invoiceNumber;
        this.action = action;
        this.actorId = actorId;
        this.actorUsername = actorUsername;
        this.occurredAt = occurredAt;
        this.changes = List.copyOf(changes);
    }

    public AuditEntryDetails toDetails() {
        return new AuditEntryDetails(new InvoiceId(invoiceId), invoiceNumber, action, actorUsername, occurredAt, changes);
    }
}
