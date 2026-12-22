package io.github.nathanielclarence.invoicing.tenant;

import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.NewTenant;
import io.github.nathanielclarence.invoicing.tenant.dto.NewUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantId;
import java.util.UUID;

public interface TenantService {

    TenantDetails createTenant(NewTenant tenant);

    /** Adds a user to the tenant and returns the user's id. */
    UUID addUser(TenantId tenantId, NewUser user);

    /**
     * The signed-in user's tenant.
     *
     * @throws org.springframework.security.authentication.AuthenticationCredentialsNotFoundException if nobody is signed in
     */
    TenantDetails currentTenant();

    /**
     * The signed-in user.
     *
     * @throws org.springframework.security.authentication.AuthenticationCredentialsNotFoundException if nobody is signed in
     */
    CurrentUser currentUser();
}
