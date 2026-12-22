package io.github.nathanielclarence.invoicing.tenant.service;

import io.github.nathanielclarence.invoicing.base.exceptions.UsernameTakenException;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.NewTenant;
import io.github.nathanielclarence.invoicing.tenant.dto.NewUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import io.github.nathanielclarence.invoicing.tenant.persistence.Tenant;
import io.github.nathanielclarence.invoicing.tenant.persistence.TenantUser;
import io.github.nathanielclarence.invoicing.tenant.repository.TenantRepository;
import io.github.nathanielclarence.invoicing.tenant.repository.TenantUserRepository;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TenantServiceImpl implements TenantService {

    private final TenantRepository tenants;
    private final TenantUserRepository users;
    private final PasswordEncoder passwordEncoder;

    TenantServiceImpl(TenantRepository tenants, TenantUserRepository users, PasswordEncoder passwordEncoder) {
        this.tenants = tenants;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public TenantDetails createTenant(NewTenant tenant) {
        return tenants.save(new Tenant(tenant.name(), tenant.currency())).toDetails();
    }

    @Override
    @Transactional
    public UUID addUser(TenantId tenantId, NewUser user) {
        if (!tenants.existsById(tenantId.value())) {
            throw new IllegalArgumentException("No tenant " + tenantId);
        }
        if (users.existsByUsername(user.username())) {
            throw new UsernameTakenException(user.username());
        }
        try {
            var hash = passwordEncoder.encode(user.password());
            return users.saveAndFlush(new TenantUser(tenantId.value(), user.username(), hash)).id();
        } catch (DataIntegrityViolationException raceWithAnotherSignUp) {
            throw new UsernameTakenException(user.username());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public TenantDetails currentTenant() {
        var tenantId = principal().tenantId();
        return tenants.findById(tenantId)
                .orElseThrow(() -> new IllegalStateException("Signed-in user's tenant " + tenantId + " is missing"))
                .toDetails();
    }

    @Override
    public CurrentUser currentUser() {
        var principal = principal();
        return new CurrentUser(principal.userId(), principal.getUsername(), new TenantId(principal.tenantId()));
    }

    private static TenantUserPrincipal principal() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserPrincipal principal) {
            return principal;
        }
        throw new AuthenticationCredentialsNotFoundException("Nobody is signed in");
    }
}
