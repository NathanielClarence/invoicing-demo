package io.github.nathanielclarence.invoicing;

import static io.github.nathanielclarence.invoicing.TenantApi.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceChange;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import io.github.nathanielclarence.invoicing.invoice.dto.NewLineItem;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class InvoiceApiIntegrationTests {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired RestTestClient client;
    @Autowired TenantService tenants;

    TenantApi api;
    CustomerDetails customer;

    @BeforeEach
    void setUp() {
        api = TenantApi.register(client, tenants, "dana");
        customer = api.createCustomer("Nguyen Landscaping");
    }

    @Test
    void invoiceGoesFromDraftToPaidAndEveryChangeIsAudited() {
        var draft = api.createDraft(customer.id(), TODAY.minusDays(30), TODAY.minusDays(1),
                line("Garden design", "2", "100.00"), line("Site visit", "1.5", "10.25"));

        assertThat(draft.number()).isEqualTo("INV-000001");
        assertThat(draft.status()).isEqualTo(InvoiceStatus.DRAFT);
        assertThat(draft.total()).isEqualByComparingTo("215.38");
        assertThat(draft.lines()).hasSize(2);

        assertThat(api.act(draft.id(), "send").status()).isEqualTo(InvoiceStatus.SENT);
        assertThat(api.act(draft.id(), "mark-overdue").status()).isEqualTo(InvoiceStatus.OVERDUE);
        var paid = api.act(draft.id(), "mark-paid");
        assertThat(paid.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(paid.paidDate()).isEqualTo(TODAY);
        assertThat(api.invoice(draft.id())).isEqualTo(paid);

        await().atMost(Duration.ofSeconds(10)).until(() -> api.auditEntries(draft.id()).size() == 4);
        var entries = api.auditEntries(draft.id());
        assertThat(entries).extracting(AuditEntryDetails::action)
                .containsExactly("CREATED", "STATUS_CHANGED", "STATUS_CHANGED", "STATUS_CHANGED");
        assertThat(entries).allSatisfy(entry -> assertThat(entry.invoiceNumber()).isEqualTo("INV-000001"));
        assertThat(entries.subList(1, 4)).extracting(entry -> entry.changes().getFirst())
                .containsExactly(new InvoiceChange("status", "DRAFT", "SENT"),
                        new InvoiceChange("status", "SENT", "OVERDUE"),
                        new InvoiceChange("status", "OVERDUE", "PAID"));
    }

    @Test
    void draftCanBeUpdatedAndDeleted() {
        var draft = api.createDraft(customer.id());

        var updated = api.put("/api/invoices/{id}",
                        new InvoiceUpdate(TODAY, TODAY.plusDays(30), List.of(line("Pruning", "4", "55.00")), draft.version()),
                        draft.id())
                .expectStatus().isOk()
                .expectBody(io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDetails.class)
                .returnResult().getResponseBody();
        assertThat(updated.total()).isEqualByComparingTo("220.00");
        assertThat(updated.dueDate()).isEqualTo(TODAY.plusDays(30));

        api.delete("/api/invoices/{id}", draft.id()).expectStatus().isNoContent();
        api.get("/api/invoices/{id}", draft.id()).expectStatus().isNotFound();
        await().atMost(Duration.ofSeconds(10)).until(() -> api.auditEntries(draft.id()).size() == 3);
        assertThat(api.auditEntries(draft.id())).extracting(AuditEntryDetails::action)
                .containsExactly("CREATED", "UPDATED", "DELETED");
    }

    @Test
    void sentInvoiceCannotBeEditedOrDeleted() {
        var sent = api.act(api.createDraft(customer.id()).id(), "send");

        api.put("/api/invoices/{id}", new InvoiceUpdate(TODAY, TODAY, List.of(), sent.version()), sent.id())
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        api.delete("/api/invoices/{id}", sent.id()).expectStatus().isEqualTo(409);
        assertThat(api.invoice(sent.id())).isEqualTo(sent);
    }

    @Test
    void invalidStatusChangesAreConflicts() {
        var draft = api.createDraft(customer.id());
        var empty = api.createDraft(customer.id(), TODAY, TODAY);

        api.post("/api/invoices/{id}/mark-paid", null, draft.id()).expectStatus().isEqualTo(409);
        api.post("/api/invoices/{id}/mark-overdue", null, draft.id()).expectStatus().isEqualTo(409);
        api.post("/api/invoices/{id}/send", null, empty.id()).expectStatus().isEqualTo(409);
        assertThat(api.invoice(draft.id()).status()).isEqualTo(InvoiceStatus.DRAFT);
    }

    @Test
    void updateWithAStaleVersionIsAConflict() {
        var draft = api.createDraft(customer.id());
        var update = new InvoiceUpdate(TODAY, TODAY.plusDays(7), List.of(line("Mulch", "1", "80.00")), draft.version());
        api.put("/api/invoices/{id}", update, draft.id()).expectStatus().isOk();

        api.put("/api/invoices/{id}", update, draft.id()).expectStatus().isEqualTo(409);
    }

    @Test
    void unknownCustomerIsNotFound() {
        api.post("/api/invoices", new NewInvoice(
                        io.github.nathanielclarence.invoicing.customer.dto.CustomerId.random(), TODAY, TODAY, List.of()))
                .expectStatus().isNotFound();
    }

    static Stream<Arguments> invalidInvoices() {
        return Stream.of(
                Arguments.of("blank description", TODAY, new NewLineItem(" ", BigDecimal.ONE, BigDecimal.TEN)),
                Arguments.of("zero quantity", TODAY, new NewLineItem("Work", BigDecimal.ZERO, BigDecimal.TEN)),
                Arguments.of("negative quantity", TODAY, new NewLineItem("Work", new BigDecimal("-1"), BigDecimal.TEN)),
                Arguments.of("negative price", TODAY, new NewLineItem("Work", BigDecimal.ONE, new BigDecimal("-0.01"))),
                Arguments.of("due before issue", TODAY.minusDays(1), new NewLineItem("Work", BigDecimal.ONE, BigDecimal.TEN)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidInvoices")
    void invalidInvoiceIsABadRequest(String reason, LocalDate dueDate, NewLineItem line) {
        api.post("/api/invoices", new NewInvoice(customer.id(), TODAY, dueDate, List.of(line)))
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.status").isEqualTo(400);

        assertThat(api.invoices()).isEmpty();
    }
}
