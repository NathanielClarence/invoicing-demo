package io.github.nathanielclarence.invoicing;

import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import io.github.nathanielclarence.invoicing.invoice.dto.NewLineItem;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.NewTenant;
import io.github.nathanielclarence.invoicing.tenant.dto.NewUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.springframework.test.web.servlet.client.RestTestClient;

/** A tenant with one signed-in user, calling the HTTP API. */
public final class TenantApi {

    private static final String PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final TenantDetails tenant;
    private final String username;

    private TenantApi(RestTestClient client, TenantDetails tenant, String username) {
        this.client = client;
        this.tenant = tenant;
        this.username = username;
    }

    /** Registers a new tenant with one user. Names are random so tests never share data. */
    public static TenantApi register(RestTestClient client, TenantService tenants, String userPrefix) {
        var suffix = UUID.randomUUID().toString().substring(0, 8);
        var tenant = tenants.createTenant(new NewTenant("Business " + suffix));
        var username = userPrefix + "-" + suffix;
        tenants.addUser(tenant.id(), new NewUser(username, PASSWORD));
        return new TenantApi(client, tenant, username);
    }

    public TenantDetails tenant() {
        return tenant;
    }

    // ---- raw requests

    public ResponseSpec get(String uri, Object... vars) {
        return client.get().uri(uri, vars).headers(h -> h.setBasicAuth(username, PASSWORD)).exchange();
    }

    public ResponseSpec post(String uri, Object body, Object... vars) {
        var spec = client.post().uri(uri, vars).headers(h -> h.setBasicAuth(username, PASSWORD));
        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.exchange();
    }

    public ResponseSpec put(String uri, Object body, Object... vars) {
        return client.put().uri(uri, vars)
                .headers(h -> h.setBasicAuth(username, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    public ResponseSpec delete(String uri, Object... vars) {
        return client.delete().uri(uri, vars).headers(h -> h.setBasicAuth(username, PASSWORD)).exchange();
    }

    // ---- typed helpers that expect success

    public CustomerDetails createCustomer(String name) {
        return post("/api/customers", new NewCustomer(name, null, null))
                .expectStatus().isCreated()
                .expectBody(CustomerDetails.class).returnResult().getResponseBody();
    }

    public CustomerDetails customer(CustomerId id) {
        return get("/api/customers/{id}", id).expectStatus().isOk()
                .expectBody(CustomerDetails.class).returnResult().getResponseBody();
    }

    public List<CustomerDetails> customers() {
        return get("/api/customers").expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<CustomerDetails>>() {}).returnResult().getResponseBody();
    }

    public InvoiceDetails createDraft(CustomerId customerId, LocalDate issueDate, LocalDate dueDate, NewLineItem... lines) {
        return post("/api/invoices", new NewInvoice(customerId, issueDate, dueDate, List.of(lines)))
                .expectStatus().isCreated()
                .expectBody(InvoiceDetails.class).returnResult().getResponseBody();
    }

    /** A draft with one line, issued 30 days ago and due yesterday, so it can be sent and marked overdue. */
    public InvoiceDetails createDraft(CustomerId customerId) {
        var today = LocalDate.now();
        return createDraft(customerId, today.minusDays(30), today.minusDays(1), line("Consulting", "2", "150.00"));
    }

    /** Sends, marks overdue or marks paid: action is send, mark-overdue or mark-paid. */
    public InvoiceDetails act(InvoiceId id, String action) {
        return post("/api/invoices/{id}/" + action, null, id).expectStatus().isOk()
                .expectBody(InvoiceDetails.class).returnResult().getResponseBody();
    }

    public InvoiceDetails invoice(InvoiceId id) {
        return get("/api/invoices/{id}", id).expectStatus().isOk()
                .expectBody(InvoiceDetails.class).returnResult().getResponseBody();
    }

    public List<InvoiceDetails> invoices() {
        return get("/api/invoices").expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<InvoiceDetails>>() {}).returnResult().getResponseBody();
    }

    public List<AuditEntryDetails> auditEntries(InvoiceId id) {
        return get("/api/audit-entries?invoiceId={id}", id).expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<AuditEntryDetails>>() {}).returnResult().getResponseBody();
    }

    public static NewLineItem line(String description, String quantity, String unitPrice) {
        return new NewLineItem(description, new BigDecimal(quantity), new BigDecimal(unitPrice));
    }
}
