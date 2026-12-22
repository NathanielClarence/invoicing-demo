package io.github.nathanielclarence.invoicing;

import static io.github.nathanielclarence.invoicing.TenantApi.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Tenant B (Bob) tries to read and change tenant A's (Alice's) data through the HTTP API. Every
 * attempt must look exactly like a request for something that doesn't exist, and afterwards Alice
 * must see her data unchanged.
 *
 * <p>Alice's records are set up so that each of Bob's requests would succeed if he were Alice:
 * the draft can be edited, deleted and sent, and the sent invoice is past due, so it can be marked
 * overdue or paid.
 */
@IntegrationTest
class TenantIsolationIntegrationTests {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired RestTestClient client;
    @Autowired TenantService tenants;

    TenantApi alice;
    TenantApi bob;
    CustomerDetails aliceCustomer;
    InvoiceDetails aliceDraft;
    InvoiceDetails aliceSent;

    @BeforeEach
    void setUp() {
        alice = TenantApi.register(client, tenants, "alice");
        bob = TenantApi.register(client, tenants, "bob");
        bob.createCustomer("Bob's own customer");

        aliceCustomer = alice.createCustomer("Alice's customer");
        aliceDraft = alice.createDraft(aliceCustomer.id());
        aliceSent = alice.act(alice.createDraft(aliceCustomer.id()).id(), "send");
        awaitAuditEntries(aliceSent.id(), 2);
    }

    private void awaitAuditEntries(InvoiceId id, int count) {
        await().atMost(Duration.ofSeconds(10)).until(() -> alice.auditEntries(id).size() == count);
    }

    private static void assertNotFound(RestTestClient.ResponseSpec response) {
        response.expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.status").isEqualTo(404);
    }

    @Test
    void bobsCustomerListDoesNotIncludeAlicesCustomers() {
        assertThat(bob.customers()).extracting(CustomerDetails::id).doesNotContain(aliceCustomer.id());
        assertThat(bob.customers()).extracting(CustomerDetails::name).containsExactly("Bob's own customer");
    }

    @Test
    void bobCannotReadAlicesCustomer() {
        assertNotFound(bob.get("/api/customers/{id}", aliceCustomer.id()));
    }

    @Test
    void bobCannotUpdateAlicesCustomer() {
        assertNotFound(bob.put("/api/customers/{id}", new CustomerUpdate("Hijacked", "bob@example.com", null),
                aliceCustomer.id()));

        assertThat(alice.customer(aliceCustomer.id())).isEqualTo(aliceCustomer);
    }

    @Test
    void bobsInvoiceListDoesNotIncludeAlicesInvoices() {
        assertThat(bob.invoices()).isEmpty();
    }

    @Test
    void bobCannotReadAlicesInvoice() {
        assertNotFound(bob.get("/api/invoices/{id}", aliceDraft.id()));
        assertNotFound(bob.get("/api/invoices/{id}", aliceSent.id()));
    }

    @Test
    void bobCannotUpdateAlicesDraft() {
        var update = new InvoiceUpdate(TODAY, TODAY.plusDays(1), List.of(line("Hijacked", "1", "0.01")),
                aliceDraft.version());

        assertNotFound(bob.put("/api/invoices/{id}", update, aliceDraft.id()));

        assertThat(alice.invoice(aliceDraft.id())).isEqualTo(aliceDraft);
    }

    @Test
    void bobCannotDeleteAlicesDraft() {
        assertNotFound(bob.delete("/api/invoices/{id}", aliceDraft.id()));

        assertThat(alice.invoice(aliceDraft.id())).isEqualTo(aliceDraft);
    }

    @ParameterizedTest
    @ValueSource(strings = {"send", "mark-overdue", "mark-paid"})
    void bobCannotChangeTheStatusOfAlicesInvoices(String action) {
        var target = action.equals("send") ? aliceDraft : aliceSent;
        var auditBefore = alice.auditEntries(target.id());

        assertNotFound(bob.post("/api/invoices/{id}/" + action, null, target.id()));

        assertThat(alice.invoice(target.id())).isEqualTo(target);
        // An audit entry would arrive asynchronously, so give it a moment to (not) appear.
        await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(2))
                .until(() -> alice.auditEntries(target.id()).equals(auditBefore));
    }

    @Test
    void bobCannotRaiseAnInvoiceAgainstAlicesCustomer() {
        var aliceInvoicesBefore = alice.invoices();

        assertNotFound(bob.post("/api/invoices",
                new NewInvoice(aliceCustomer.id(), TODAY, TODAY.plusDays(14), List.of(line("Work", "1", "10.00")))));

        assertThat(bob.invoices()).isEmpty();
        assertThat(alice.invoices()).isEqualTo(aliceInvoicesBefore);
    }

    @Test
    void bobCannotReadTheAuditTrailOfAlicesInvoice() {
        assertThat(bob.auditEntries(aliceSent.id())).isEmpty();
        assertThat(alice.auditEntries(aliceSent.id())).hasSize(2);
    }

    @Test
    void aTenantIdInTheRequestBodyIsIgnored() {
        var body = Map.of("name", "Planted customer", "tenantId", alice.tenant().id().value().toString());

        var created = bob.post("/api/customers", body)
                .expectStatus().isCreated()
                .expectBody(CustomerDetails.class).returnResult().getResponseBody();

        assertThat(bob.customers()).extracting(CustomerDetails::id).contains(created.id());
        assertThat(alice.customers()).extracting(CustomerDetails::id).doesNotContain(created.id());
        assertNotFound(alice.get("/api/customers/{id}", created.id()));
    }

    @Test
    void requestsWithoutValidCredentialsAreRejected() {
        client.get().uri("/api/invoices").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/invoices").headers(h -> h.setBasicAuth("nobody", "wrong-password"))
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void aliceStillSeesHerOwnData() {
        assertThat(alice.invoices()).extracting(InvoiceDetails::status)
                .containsExactlyInAnyOrder(InvoiceStatus.DRAFT, InvoiceStatus.SENT);
    }
}
