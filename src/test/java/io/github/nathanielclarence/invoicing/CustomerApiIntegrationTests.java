package io.github.nathanielclarence.invoicing;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class CustomerApiIntegrationTests {

    @Autowired RestTestClient client;
    @Autowired TenantService tenants;

    TenantApi api;

    @BeforeEach
    void setUp() {
        api = TenantApi.register(client, tenants, "carol");
    }

    @Test
    void returnsTheSignedInUsersTenant() {
        var tenant = api.get("/api/tenant").expectStatus().isOk()
                .expectBody(TenantDetails.class).returnResult().getResponseBody();

        assertThat(tenant).isEqualTo(api.tenant());
    }

    @Test
    void createsReadsUpdatesAndListsCustomers() {
        var created = api.post("/api/customers", new NewCustomer("Walsh Joinery", "accounts@walsh.example", "3 Mill Rd"))
                .expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody(CustomerDetails.class).returnResult().getResponseBody();
        var other = api.createCustomer("Adams Electrical");

        assertThat(api.customer(created.id())).isEqualTo(created);

        var updated = api.put("/api/customers/{id}", new CustomerUpdate("Walsh Joinery Pty Ltd", null, "4 Mill Rd"),
                        created.id())
                .expectStatus().isOk()
                .expectBody(CustomerDetails.class).returnResult().getResponseBody();

        assertThat(updated).isEqualTo(new CustomerDetails(created.id(), "Walsh Joinery Pty Ltd", null, "4 Mill Rd"));
        assertThat(api.customers()).containsExactly(other, updated);
    }

    @Test
    void invalidCustomerIsABadRequest() {
        api.post("/api/customers", new NewCustomer(" ", "not-an-email", null))
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }
}
