package io.github.nathanielclarence.invoicing.tenant.service;

import io.github.nathanielclarence.invoicing.tenant.persistence.TenantUser;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The signed-in user. Carries the user's tenant, which is the only source of the current tenant. */
final class TenantUserPrincipal implements UserDetails, CredentialsContainer {

    private final UUID userId;
    private final UUID tenantId;
    private final String username;
    private String passwordHash;

    TenantUserPrincipal(TenantUser user) {
        this.userId = user.id();
        this.tenantId = user.tenantId();
        this.username = user.username();
        this.passwordHash = user.passwordHash();
    }

    UUID userId() {
        return userId;
    }

    UUID tenantId() {
        return tenantId;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }
}
