package io.github.nathanielclarence.invoicing.invoice.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.nathanielclarence.invoicing.base.exceptions.InvoiceStateException;
import io.github.nathanielclarence.invoicing.invoice.dto.InvoiceStatus;
import io.github.nathanielclarence.invoicing.invoice.dto.NewLineItem;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class InvoiceTest {

    private static final LocalDate ISSUED = LocalDate.of(2027, 1, 4);
    private static final LocalDate DUE = LocalDate.of(2027, 2, 3);

    private static NewLineItem line(String quantity, String unitPrice) {
        return new NewLineItem("Work", new BigDecimal(quantity), new BigDecimal(unitPrice));
    }

    private static Invoice draft(NewLineItem... lines) {
        return Invoice.draft(UUID.randomUUID(), UUID.randomUUID(), "INV-000001", "AUD", ISSUED, DUE, List.of(lines));
    }

    private static Invoice sent() {
        var invoice = draft(line("1", "100.00"));
        invoice.send();
        return invoice;
    }

    @Nested
    class Totals {

        @Test
        void lineTotalIsQuantityTimesUnitPriceRoundedHalfUpToCents() {
            var invoice = draft(line("1.5", "10.25"), line("0.333", "10.00"));

            assertThat(invoice.lines()).extracting(LineItem::lineTotal)
                    .containsExactly(new BigDecimal("15.38"), new BigDecimal("3.33"));
        }

        @Test
        void invoiceTotalIsTheSumOfTheRoundedLineTotals() {
            var invoice = draft(line("2", "100.00"), line("1.5", "10.25"), line("0.005", "1.00"));

            // 200.00 + 15.38 + 0.01 (0.005 rounds half-up)
            assertThat(invoice.total()).isEqualByComparingTo("215.39");
        }

        @Test
        void draftWithoutLinesTotalsZero() {
            assertThat(draft().total()).isEqualByComparingTo("0.00");
        }

        @Test
        void updatingADraftReplacesItsLinesAndTotal() {
            var invoice = draft(line("1", "10.00"));

            invoice.updateDraft(ISSUED, DUE, List.of(line("3", "20.00")));

            assertThat(invoice.lines()).hasSize(1);
            assertThat(invoice.total()).isEqualByComparingTo("60.00");
        }
    }

    @Nested
    class Sending {

        @Test
        void draftWithALineCanBeSent() {
            var invoice = draft(line("1", "10.00"));

            invoice.send();

            assertThat(invoice.status()).isEqualTo(InvoiceStatus.SENT);
        }

        @Test
        void draftWithoutLinesCannotBeSent() {
            var invoice = draft();

            assertThatThrownBy(invoice::send).isInstanceOf(InvoiceStateException.class);
            assertThat(invoice.status()).isEqualTo(InvoiceStatus.DRAFT);
        }

        @Test
        void sentInvoiceCannotBeSentAgain() {
            assertThatThrownBy(sent()::send).isInstanceOf(InvoiceStateException.class);
        }
    }

    @Nested
    class Overdue {

        @Test
        void sentInvoiceCannotBeOverdueOnOrBeforeItsDueDate() {
            var invoice = sent();

            assertThatThrownBy(() -> invoice.markOverdue(DUE)).isInstanceOf(InvoiceStateException.class);
            assertThat(invoice.status()).isEqualTo(InvoiceStatus.SENT);
        }

        @Test
        void sentInvoiceIsOverdueAfterItsDueDate() {
            var invoice = sent();

            invoice.markOverdue(DUE.plusDays(1));

            assertThat(invoice.status()).isEqualTo(InvoiceStatus.OVERDUE);
        }

        @Test
        void draftCannotBeOverdue() {
            var invoice = draft(line("1", "10.00"));

            assertThatThrownBy(() -> invoice.markOverdue(DUE.plusDays(1))).isInstanceOf(InvoiceStateException.class);
        }
    }

    @Nested
    class Paying {

        @Test
        void sentInvoiceCanBePaidAndRecordsThePaidDate() {
            var invoice = sent();

            invoice.markPaid(DUE);

            assertThat(invoice.status()).isEqualTo(InvoiceStatus.PAID);
            assertThat(invoice.paidDate()).isEqualTo(DUE);
        }

        @Test
        void overdueInvoiceCanBePaid() {
            var invoice = sent();
            invoice.markOverdue(DUE.plusDays(1));

            invoice.markPaid(DUE.plusDays(5));

            assertThat(invoice.status()).isEqualTo(InvoiceStatus.PAID);
            assertThat(invoice.paidDate()).isEqualTo(DUE.plusDays(5));
        }

        @Test
        void draftCannotBePaid() {
            var invoice = draft(line("1", "10.00"));

            assertThatThrownBy(() -> invoice.markPaid(DUE)).isInstanceOf(InvoiceStateException.class);
            assertThat(invoice.paidDate()).isNull();
        }

        @Test
        void paidInvoiceCannotChangeStatusAgain() {
            var invoice = sent();
            invoice.markPaid(DUE);

            assertThatThrownBy(invoice::send).isInstanceOf(InvoiceStateException.class);
            assertThatThrownBy(() -> invoice.markOverdue(DUE.plusDays(1))).isInstanceOf(InvoiceStateException.class);
            assertThatThrownBy(() -> invoice.markPaid(DUE)).isInstanceOf(InvoiceStateException.class);
        }
    }

    @Nested
    class EditingAndDeleting {

        @Test
        void draftCanBeDeleted() {
            draft().checkCanDelete();
        }

        @Test
        void onlyDraftsCanBeEditedOrDeleted() {
            var invoice = sent();

            assertThatThrownBy(() -> invoice.updateDraft(ISSUED, DUE, List.of(line("1", "1.00"))))
                    .isInstanceOf(InvoiceStateException.class);
            assertThatThrownBy(invoice::checkCanDelete).isInstanceOf(InvoiceStateException.class);
            assertThat(invoice.total()).isEqualByComparingTo("100.00");
        }

        @Test
        void dueDateBeforeIssueDateIsRefused() {
            assertThatThrownBy(() -> Invoice.draft(UUID.randomUUID(), UUID.randomUUID(), "INV-000001", "AUD",
                    DUE, ISSUED, List.of())).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
