package com.travel.invoicing.service;

import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.exception.InvoiceTotalOutOfRangeException;
import com.travel.invoicing.model.TransactionType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceCalculatorTest {

    private final InvoiceCalculator calculator =
            new InvoiceCalculator(JsonMapper.builder().build());

    private static InvoiceLineEmbeddable line(
            TransactionType type,
            String total,
            String metadata,
            List<TaxLineEmbeddable> taxLines,
            List<FeeLineEmbeddable> feeLines) {
        return new InvoiceLineEmbeddable(
                "txn_" + total,
                type,
                "ext_" + total,
                "EUR",
                Instant.EPOCH,
                new BigDecimal(total),
                metadata,
                taxLines,
                feeLines);
    }

    private static InvoiceLineEmbeddable line(TransactionType type, String total) {
        return line(type, total, "{}", List.of(), List.of());
    }

    private static InvoiceLineEmbeddable navanFee(String feeKind, String total) {
        return line(TransactionType.NAVAN_FEE, total, "{\"fee_kind\":\"" + feeKind + "\"}", List.of(), List.of());
    }

    private static TaxLineEmbeddable tax(String name, String rate, String amount) {
        return new TaxLineEmbeddable(name, rate == null ? null : new BigDecimal(rate), new BigDecimal(amount));
    }

    private static FeeLineEmbeddable fee(String name, String amount) {
        return new FeeLineEmbeddable(name, new BigDecimal(amount));
    }

    private static List<InvoiceLineEmbeddable> seedLines() {
        return List.of(
                line(
                        TransactionType.FLIGHT,
                        "220.00",
                        "{}",
                        List.of(tax("Airport tax", null, "15.00")),
                        List.of(fee("YQ", "25.00"))),
                line(TransactionType.HOTEL, "331.70", "{}", List.of(tax("VAT", "0.070000", "21.70")), List.of()),
                line(TransactionType.RAIL, "94.00", "{}", List.of(), List.of(fee("Booking fee", "4.00"))),
                navanFee("trip_fee", "25.00"),
                navanFee("agent_call_fee", "15.00"));
    }

    @Test
    void seedTotalsMatchTheExpectedInvoice() {
        List<InvoiceLineEmbeddable> lines = seedLines();

        Map<String, BigDecimal> totals = calculator.totals(lines, calculator.grandTotal(lines));

        assertThat(totals)
                .containsExactly(
                        Map.entry("flight", new BigDecimal("220.00")),
                        Map.entry("hotel", new BigDecimal("331.70")),
                        Map.entry("rail", new BigDecimal("94.00")),
                        Map.entry("trip_fee", new BigDecimal("25.00")),
                        Map.entry("agent_call_fee", new BigDecimal("15.00")),
                        Map.entry("grand_total", new BigDecimal("685.70")));
    }

    @Test
    void seedRollupsMatchTheExpectedInvoiceExamples() {
        List<InvoiceLineEmbeddable> lines = seedLines();

        assertThat(calculator.taxRollup(lines))
                .containsExactly(tax("Airport tax", null, "15.00"), tax("VAT", "0.07", "21.70"));
        assertThat(calculator.feeRollup(lines)).containsExactly(fee("YQ", "25.00"), fee("Booking fee", "4.00"));
    }

    @Test
    void taxRollupGroupsByNameAndNumericRateInFirstAppearanceOrder() {
        List<InvoiceLineEmbeddable> lines = List.of(
                line(
                        TransactionType.HOTEL,
                        "100.00",
                        "{}",
                        List.of(tax("VAT", "0.070000", "7.00"), tax("City tax", null, "2.00")),
                        List.of()),
                line(
                        TransactionType.HOTEL,
                        "200.00",
                        "{}",
                        List.of(tax("VAT", "0.07", "14.00"), tax("VAT", "0.10", "1.00"), tax("City tax", null, "3.00")),
                        List.of()));

        assertThat(calculator.taxRollup(lines))
                .containsExactly(tax("VAT", "0.07", "21.00"), tax("City tax", null, "5.00"), tax("VAT", "0.1", "1.00"));
    }

    @Test
    void feeRollupSumsFeesWithTheSameName() {
        List<InvoiceLineEmbeddable> lines = List.of(
                line(TransactionType.FLIGHT, "10.00", "{}", List.of(), List.of(fee("YQ", "2.50"))),
                line(TransactionType.RAIL, "20.00", "{}", List.of(), List.of(fee("Booking fee", "1.00"))),
                line(TransactionType.FLIGHT, "30.00", "{}", List.of(), List.of(fee("YQ", "2.50"))));

        assertThat(calculator.feeRollup(lines)).containsExactly(fee("YQ", "5.00"), fee("Booking fee", "1.00"));
    }

    @Test
    void totalsContainOnlyPresentTypesWithTypesBeforeFeeKindsAndGrandTotalLast() {
        List<InvoiceLineEmbeddable> lines = List.of(
                navanFee("agent_call_fee", "15.00"),
                line(TransactionType.RAIL, "94.00"),
                navanFee("agent_call_fee", "5.00"),
                line(TransactionType.FLIGHT, "220.00"));

        assertThat(calculator.totals(lines, calculator.grandTotal(lines)))
                .containsExactly(
                        Map.entry("flight", new BigDecimal("220.00")),
                        Map.entry("rail", new BigDecimal("94.00")),
                        Map.entry("agent_call_fee", new BigDecimal("20.00")),
                        Map.entry("grand_total", new BigDecimal("334.00")));
    }

    @Test
    void grandTotalAtTheSupportedMaximumIsAccepted() {
        List<InvoiceLineEmbeddable> lines = List.of(line(TransactionType.FLIGHT, "99999999999999999.99"));

        assertThat(calculator.grandTotal(lines)).isEqualByComparingTo(InvoiceCalculator.MAX_TOTAL);
    }

    @Test
    void grandTotalAboveTheSupportedMaximumIsRejected() {
        List<InvoiceLineEmbeddable> lines =
                List.of(line(TransactionType.FLIGHT, "99999999999999999.99"), line(TransactionType.HOTEL, "0.01"));

        assertThatThrownBy(() -> calculator.grandTotal(lines))
                .isInstanceOf(InvoiceTotalOutOfRangeException.class)
                .hasMessage("Invoice total exceeds supported range.");
    }
}
