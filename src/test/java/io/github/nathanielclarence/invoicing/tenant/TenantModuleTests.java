package io.github.nathanielclarence.invoicing.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.nathanielclarence.invoicing.TestcontainersConfiguration;
import io.github.nathanielclarence.invoicing.base.exceptions.UsernameTakenException;
import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.NewTenant;
import io.github.nathanielclarence.invoicing.tenant.dto.NewUser;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class TenantModuleTests {

    @Autowired TenantService tenants;
    @Autowired UserDetailsService userDetailsService;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void createsATenantWithTheGivenCurrency() {
        var tenant = tenants.createTenant(new NewTenant(unique("Plumbing"), "NZD"));

        assertThat(tenant.id()).isNotNull();
        assertThat(tenant.currency()).isEqualTo("NZD");
    }

    @Test
    void storesABcryptHashNotThePassword() {
        var tenant = tenants.createTenant(new NewTenant(unique("Bakery")));
        var userId = tenants.addUser(tenant.id(), new NewUser(unique("baker"), "correct-horse-battery"));

        var stored = jdbc.queryForObject("select password_hash from tenant_user where id = ?", String.class, userId);

        assertThat(stored).startsWith("$2").doesNotContain("correct-horse-battery");
        assertThat(passwordEncoder.matches("correct-horse-battery", stored)).isTrue();
    }

    @Test
    void usernameAlreadyUsedByAnotherTenantIsRefused() {
        var username = unique("sam");
        var first = tenants.createTenant(new NewTenant(unique("First")));
        var second = tenants.createTenant(new NewTenant(unique("Second")));
        tenants.addUser(first.id(), new NewUser(username, "correct-horse-battery"));

        assertThatThrownBy(() -> tenants.addUser(second.id(), new NewUser(username, "another-password")))
                .isInstanceOf(UsernameTakenException.class);
    }

    @Test
    void currentTenantIsTheSignedInUsersTenant() {
        var tenant = tenants.createTenant(new NewTenant(unique("Florist")));
        var username = unique("flo");
        var userId = tenants.addUser(tenant.id(), new NewUser(username, "correct-horse-battery"));
        var principal = userDetailsService.loadUserByUsername(username);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));

        assertThat(tenants.currentTenant()).isEqualTo(tenant);
        assertThat(tenants.currentUser()).isEqualTo(new CurrentUser(userId, username, tenant.id()));
    }

    @Test
    void currentTenantFailsWhenNobodyIsSignedIn() {
        assertThatThrownBy(tenants::currentTenant).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        assertThatThrownBy(tenants::currentUser).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }
}
