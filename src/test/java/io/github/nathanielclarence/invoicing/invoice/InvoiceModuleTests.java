package io.github.nathanielclarence.invoicing.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import io.github.nathanielclarence.invoicing.TestData;
import io.github.nathanielclarence.invoicing.TestcontainersConfiguration;
import io.github.nathanielclarence.invoicing.customer.CustomerService;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.base.exceptions.CustomerNotFoundException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceNotFoundException;
import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceVersionConflictException;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceCreated;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceDeleted;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatusChanged;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdate;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceUpdated;
import io.github.nathanielclarence.invoicing.invoice.dto.NewInvoice;
import io.github.nathanielclarence.invoicing.invoice.dto.NewLineItem;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.AssertablePublishedEvents;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class InvoiceModuleTests {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired InvoiceService invoices;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean TenantService tenants;
    @MockitoBean CustomerService customers;

    TenantDetails tenantA;
    CurrentUser userA;
    CustomerDetails customerA;

    @BeforeEach
    void setUp() {
        tenantA = TestData.insertTenant(jdbc);
        userA = TestData.userOf(tenantA);
        customerA = TestData.insertCustomer(jdbc, tenantA.id(), "Customer A");
        signInAs(tenantA, userA, customerA);
    }

    private void signInAs(TenantDetails tenant, CurrentUser user, CustomerDetails customer) {
        when(tenants.currentTenant()).thenReturn(tenant);
        when(tenants.currentUser()).thenReturn(user);
        // doThrow/doReturn: a second when(customers.get(..)) would run into the first stub and throw.
        doThrow(new CustomerNotFoundException(CustomerId.random().value())).when(customers).get(any());
        doReturn(customer).when(customers).get(customer.id());
    }

    private static NewInvoice newInvoice(CustomerId customerId) {
        return new NewInvoice(customerId, TODAY, TODAY.plusDays(14),
                List.of(new NewLineItem("Design work", new BigDecimal("3"), new BigDecimal("120.00"))));
    }

    @Test
    void creatingADraftPublishesInvoiceCreated(AssertablePublishedEvents events) {
        var invoice = invoices.createDraft(newInvoice(customerA.id()));

        assertThat(invoice.status()).isEqualTo(InvoiceStatus.DRAFT);
        assertThat(invoice.total()).isEqualByComparingTo("360.00");
        assertThat(invoice.currency()).isEqualTo("AUD");
        assertThat(events).contains(InvoiceCreated.class)
                .matchingValue(InvoiceCreated::invoiceId, invoice.id())
                .matchingValue(InvoiceCreated::tenantId, tenantA.id())
                .matchingValue(InvoiceCreated::actorUsername, userA.username());
    }

    @Test
    void sendingPublishesInvoiceStatusChanged(AssertablePublishedEvents events) {
        var invoice = invoices.createDraft(newInvoice(customerA.id()));

        invoices.send(invoice.id());

        assertThat(events).contains(InvoiceStatusChanged.class)
                .matchingValue(InvoiceStatusChanged::invoiceId, invoice.id())
                .matchingValue(InvoiceStatusChanged::from, InvoiceStatus.DRAFT)
                .matchingValue(InvoiceStatusChanged::to, InvoiceStatus.SENT);
    }

    @Test
    void updatingAndDeletingADraftPublishEvents(AssertablePublishedEvents events) {
        var invoice = invoices.createDraft(newInvoice(customerA.id()));

        var updated = invoices.updateDraft(invoice.id(), new InvoiceUpdate(TODAY, TODAY.plusDays(30),
                List.of(new NewLineItem("Revised work", BigDecimal.ONE, new BigDecimal("50.00"))), invoice.version()));
        invoices.deleteDraft(invoice.id());

        assertThat(updated.total()).isEqualByComparingTo("50.00");
        assertThat(events).contains(InvoiceUpdated.class).matchingValue(InvoiceUpdated::invoiceId, invoice.id());
        assertThat(events).contains(InvoiceDeleted.class).matchingValue(InvoiceDeleted::invoiceId, invoice.id());
        assertThatThrownBy(() -> invoices.get(invoice.id())).isInstanceOf(InvoiceNotFoundException.class);
    }

    @Test
    void numbersRunInSequencePerTenant() {
        var first = invoices.createDraft(newInvoice(customerA.id()));
        var second = invoices.createDraft(newInvoice(customerA.id()));

        var tenantB = TestData.insertTenant(jdbc);
        var customerB = TestData.insertCustomer(jdbc, tenantB.id(), "Customer B");
        signInAs(tenantB, TestData.userOf(tenantB), customerB);
        var firstOfB = invoices.createDraft(newInvoice(customerB.id()));

        assertThat(first.number()).isEqualTo("INV-000001");
        assertThat(second.number()).isEqualTo("INV-000002");
        assertThat(firstOfB.number()).isEqualTo("INV-000001");
    }

    @Test
    void draftsCreatedAtTheSameTimeGetDifferentNumbers() throws Exception {
        List<Callable<String>> creates = IntStream.range(0, 10)
                .<Callable<String>>mapToObj(i -> () -> invoices.createDraft(newInvoice(customerA.id())).number())
                .toList();

        List<String> numbers = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(10)) {
            for (Future<String> result : executor.invokeAll(creates)) {
                numbers.add(result.get());
            }
        }

        assertThat(numbers).doesNotHaveDuplicates().hasSize(10)
                .containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 10)
                        .mapToObj(i -> "INV-%06d".formatted(i)).toList());
    }

    @Test
    void updateWithAStaleVersionIsAConflict() {
        var invoice = invoices.createDraft(newInvoice(customerA.id()));
        var update = new InvoiceUpdate(TODAY, TODAY.plusDays(7), List.of(), invoice.version());
        invoices.updateDraft(invoice.id(), update);

        assertThatThrownBy(() -> invoices.updateDraft(invoice.id(), update))
                .isInstanceOf(InvoiceVersionConflictException.class);
    }

    @Test
    void unknownCustomerIsNotFoundAndNothingIsSaved() {
        assertThatThrownBy(() -> invoices.createDraft(newInvoice(CustomerId.random())))
                .isInstanceOf(CustomerNotFoundException.class);

        var saved = jdbc.queryForObject("select count(*) from invoice where tenant_id = ?", Long.class,
                tenantA.id().value());
        assertThat(saved).isZero();
    }
}
