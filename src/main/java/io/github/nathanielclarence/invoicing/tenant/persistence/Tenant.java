package io.github.nathanielclarence.invoicing.tenant.persistence;

import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "tenant")
public class Tenant {

    @Id
    private UUID id;

    private String name;

    private String currency;

    protected Tenant() {
    }

    public Tenant(String name, String currency) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.currency = currency;
    }

    public TenantDetails toDetails() {
        return new TenantDetails(new TenantId(id), name, currency);
    }
}
