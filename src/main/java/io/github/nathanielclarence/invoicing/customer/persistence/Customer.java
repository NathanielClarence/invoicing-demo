package io.github.nathanielclarence.invoicing.customer.persistence;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer")
public class Customer {

    @Id
    private UUID id;

    @Column(name = "tenant_id", updatable = false)
    private UUID tenantId;

    private String name;

    private String email;

    @Column(name = "billing_address")
    private String billingAddress;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Customer() {
    }

    public Customer(UUID tenantId, String name, String email, String billingAddress, Instant now) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        update(name, email, billingAddress, now);
    }

    public void update(String name, String email, String billingAddress, Instant now) {
        this.name = name;
        this.email = email;
        this.billingAddress = billingAddress;
        this.updatedAt = now;
    }

    public CustomerDetails toDetails() {
        return new CustomerDetails(new CustomerId(id), name, email, billingAddress);
    }
}
