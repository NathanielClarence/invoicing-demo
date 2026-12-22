package io.github.nathanielclarence.invoicing.invoice.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/** One line of an invoice. The line total is rounded half-up to cents. */
@Entity
@Table(name = "invoice_line_item")
public class LineItem {

    @Id
    private UUID id;

    @Column(name = "tenant_id", updatable = false)
    private UUID tenantId;

    private int position;

    private String description;

    private BigDecimal quantity;

    @Column(name = "unit_price")
    private BigDecimal unitPrice;

    @Column(name = "line_total")
    private BigDecimal lineTotal;

    protected LineItem() {
    }

    public LineItem(UUID tenantId, int position, String description, BigDecimal quantity, BigDecimal unitPrice) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.position = position;
        this.description = description;
        // Same scale as the database columns, so a new invoice reads the same as a stored one.
        // Validation already limits the decimal places, so this never rounds.
        this.quantity = quantity.setScale(3, RoundingMode.UNNECESSARY);
        this.unitPrice = unitPrice.setScale(2, RoundingMode.UNNECESSARY);
        this.lineTotal = this.quantity.multiply(this.unitPrice).setScale(2, RoundingMode.HALF_UP);
    }

    public String description() {
        return description;
    }

    public BigDecimal quantity() {
        return quantity;
    }

    public BigDecimal unitPrice() {
        return unitPrice;
    }

    public BigDecimal lineTotal() {
        return lineTotal;
    }
}
