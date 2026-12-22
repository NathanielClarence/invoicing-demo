package io.github.nathanielclarence.invoicing.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import io.github.nathanielclarence.invoicing.TestData;
import io.github.nathanielclarence.invoicing.TestcontainersConfiguration;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import io.github.nathanielclarence.invoicing.base.exceptions.CustomerNotFoundException;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class CustomerModuleTests {

    @Autowired CustomerService customers;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean TenantService tenants;

    TenantDetails tenantA;
    TenantDetails tenantB;

    @BeforeEach
    void setUp() {
        tenantA = TestData.insertTenant(jdbc);
        tenantB = TestData.insertTenant(jdbc);
    }

    private void signInAs(TenantDetails tenant) {
        when(tenants.currentTenant()).thenReturn(tenant);
        when(tenants.currentUser()).thenReturn(TestData.userOf(tenant));
    }

    @Test
    void createsAndListsCustomersInTheCurrentTenantOnly() {
        signInAs(tenantA);
        var zed = customers.create(new NewCustomer("Zed Pty Ltd", "accounts@zed.example", "1 Long St"));
        var abe = customers.create(new NewCustomer("Abe & Co", null, null));
        signInAs(tenantB);
        var other = customers.create(new NewCustomer("Other tenant's customer", null, null));

        signInAs(tenantA);
        assertThat(customers.list()).containsExactly(abe, zed);
        assertThat(customers.get(zed.id())).isEqualTo(zed);

        signInAs(tenantB);
        assertThat(customers.list()).containsExactly(other);
    }

    @Test
    void updatesACustomer() {
        signInAs(tenantA);
        var customer = customers.create(new NewCustomer("Old name", null, null));

        var updated = customers.update(customer.id(), new CustomerUpdate("New name", "new@example.com", "2 Short St"));

        assertThat(updated).isEqualTo(new CustomerDetails(customer.id(), "New name", "new@example.com", "2 Short St"));
        assertThat(customers.get(customer.id())).isEqualTo(updated);
    }

    @Test
    void anotherTenantsCustomerIsNotFound() {
        signInAs(tenantA);
        var customer = customers.create(new NewCustomer("Tenant A's customer", null, null));

        signInAs(tenantB);
        assertThatThrownBy(() -> customers.get(customer.id())).isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> customers.update(customer.id(), new CustomerUpdate("Hijacked", null, null)))
                .isInstanceOf(CustomerNotFoundException.class);

        signInAs(tenantA);
        assertThat(customers.get(customer.id()).name()).isEqualTo("Tenant A's customer");
    }
}
