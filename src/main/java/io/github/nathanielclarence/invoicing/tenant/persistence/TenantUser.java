package io.github.nathanielclarence.invoicing.tenant.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "tenant_user")
public class TenantUser {

    @Id
    private UUID id;

    @Column(name = "tenant_id")
    private UUID tenantId;

    private String username;

    @Column(name = "password_hash")
    private String passwordHash;

    protected TenantUser() {
    }

    public TenantUser(UUID tenantId, String username, String passwordHash) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public UUID id() {
        return id;
    }

    public UUID tenantId() {
        return tenantId;
    }

    public String username() {
        return username;
    }

    public String passwordHash() {
        return passwordHash;
    }
}
