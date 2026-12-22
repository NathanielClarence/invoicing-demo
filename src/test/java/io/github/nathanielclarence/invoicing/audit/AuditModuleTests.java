package io.github.nathanielclarence.invoicing.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import io.github.nathanielclarence.invoicing.TestData;
import io.github.nathanielclarence.invoicing.TestcontainersConfiguration;
import io.github.nathanielclarence.invoicing.audit.dto.AuditEntryDetails;
import io.github.nathanielclarence.invoicing.audit.service.AuditRecorder;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceChange;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceId;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatusChanged;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.CurrentUser;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class AuditModuleTests {

    @Autowired AuditService audit;
    @Autowired AuditRecorder recorder;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean TenantService tenants;

    TenantDetails tenant;
    CurrentUser user;

    @BeforeEach
    void setUp() {
        tenant = TestData.insertTenant(jdbc);
        user = TestData.userOf(tenant);
        when(tenants.currentTenant()).thenReturn(tenant);
        when(tenants.currentUser()).thenReturn(user);
    }

    private InvoiceStatusChanged sent(InvoiceId invoiceId) {
        return new InvoiceStatusChanged(UUID.randomUUID(), tenant.id(), invoiceId, "INV-000042",
                user.userId(), user.username(), Instant.now().truncatedTo(ChronoUnit.MICROS),
                InvoiceStatus.DRAFT, InvoiceStatus.SENT,
                List.of(new InvoiceChange("status", "DRAFT", "SENT")));
    }

    @Test
    void recordsAnAuditEntryWhenAnInvoiceStatusChanges(Scenario scenario) {
        var invoiceId = InvoiceId.random();
        var event = sent(invoiceId);

        scenario.publish(event)
                .andWaitForStateChange(() -> audit.entriesForInvoice(invoiceId), entries -> !entries.isEmpty())
                .andVerify(entries -> assertThat(entries).containsExactly(new AuditEntryDetails(
                        invoiceId, "INV-000042", "STATUS_CHANGED", user.username(), event.occurredAt(),
                        List.of(new InvoiceChange("status", "DRAFT", "SENT")))));
    }

    @Test
    void anEventDeliveredTwiceIsRecordedOnce() {
        var invoiceId = InvoiceId.random();
        var event = sent(invoiceId);

        recorder.record(event);
        recorder.record(event);

        assertThat(audit.entriesForInvoice(invoiceId)).hasSize(1);
    }

    @Test
    void anotherTenantsEntriesAreNotReturned() {
        var invoiceId = InvoiceId.random();
        recorder.record(sent(invoiceId));

        var otherTenant = TestData.insertTenant(jdbc);
        when(tenants.currentTenant()).thenReturn(otherTenant);

        assertThat(audit.entriesForInvoice(invoiceId)).isEmpty();
    }
}
