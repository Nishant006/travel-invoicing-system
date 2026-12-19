package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.SqlStatementRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceMutationIT extends AbstractApiIT {

    @Autowired
    SqlStatementRecorder sql;

    private static final String MISSING_INVOICE = "inv_missing";

    private static List<String> lineIds(JsonNode invoice) {
        return invoice.get("lines")
                .valueStream()
                .map(line -> line.get("transaction_id").asString())
                .toList();
    }

    private String invoice(List<String> transactionIds) {
        RestTestClient.ResponseSpec created = postJson("/invoices", Map.of("transaction_ids", transactionIds));
        created.expectStatus().isCreated();
        return body(created).get("id").asString();
    }

    private RestTestClient.ResponseSpec patchInvoice(String invoiceId, List<String> transactionIds) {
        return patchJson("/invoices/" + invoiceId, Map.of("transaction_ids", transactionIds));
    }

    @Test
    void patchRebuildsTheSnapshotFromTheCurrentTransactions() throws IOException {
        String flight = create(seed("flight"));
        String hotel = create(seed("hotel"));
        String invoiceId = invoice(List.of(flight));
        JsonNode before = body(get("/invoices/" + invoiceId));
        patchJson("/transactions/" + hotel, "{\"total\": 300}").expectStatus().isOk();

        RestTestClient.ResponseSpec response = patchInvoice(invoiceId, List.of(hotel, flight));

        response.expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode patched = body(response);
        assertThat(body(get("/invoices/" + invoiceId))).isEqualTo(patched);
        assertThat(patched.get("id")).isEqualTo(before.get("id"));
        assertThat(patched.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(lineIds(patched)).containsExactly(hotel, flight);
        assertThat(patched.get("lines").get(0).get("total").decimalValue()).isEqualByComparingTo("300.00");
        assertThat(patched.get("totals").get("hotel").decimalValue()).isEqualByComparingTo("300.00");
        assertThat(patched.get("totals").get("grand_total").decimalValue()).isEqualByComparingTo("520.00");
        assertThat(count("invoice_lines")).isEqualTo(2);
    }

    @Test
    void patchAcceptsTheSingleIdShapeAndReleasesDroppedTransactions() throws IOException {
        String flight = create(seed("flight"));
        String rail = create(seed("rail"));
        String invoiceId = invoice(List.of(flight, rail));

        JsonNode patched = body(patchJson("/invoices/" + invoiceId, Map.of("transaction_id", rail))
                .expectStatus()
                .isOk());

        assertThat(lineIds(patched)).containsExactly(rail);
        assertThat(count("invoice_lines")).isEqualTo(1);
        patchJson("/transactions/" + flight, "{\"total\": 1}").expectStatus().isOk();
        patchJson("/transactions/" + rail, "{\"total\": 1}").expectStatus().isEqualTo(409);
    }

    @Test
    void patchWithMixedCurrenciesReturns409AndLeavesTheInvoiceUnchanged() throws IOException {
        String eur = create(seed("flight"));
        String usd = create(seed("rail").put("external_id", "rail-usd").put("currency", "USD"));
        String invoiceId = invoice(List.of(eur));
        JsonNode before = body(get("/invoices/" + invoiceId));

        assertProblem(
                patchInvoice(invoiceId, List.of(eur, usd)),
                HttpStatus.CONFLICT,
                "Transactions on one invoice must share a currency; found EUR, USD.");

        assertThat(body(get("/invoices/" + invoiceId))).isEqualTo(before);
        assertThat(count("invoice_lines")).isEqualTo(1);
    }

    @Test
    void patchAboveTheSupportedRangeReturns400AndLeavesTheInvoiceUnchanged() throws IOException {
        BigDecimal max = new BigDecimal("99999999999999999.99");
        String first = create(seed("trip_fee").put("external_id", "fee-max-1").put("total", max));
        String second = create(seed("trip_fee").put("external_id", "fee-max-2").put("total", max));
        String invoiceId = invoice(List.of(first));
        JsonNode before = body(get("/invoices/" + invoiceId));

        assertProblem(
                patchInvoice(invoiceId, List.of(first, second)),
                HttpStatus.BAD_REQUEST,
                "Invoice total exceeds supported range.");

        assertThat(body(get("/invoices/" + invoiceId))).isEqualTo(before);
    }

    @Test
    void patchErrorsFollowBodyThenRepeatedIdThenMissingInvoiceThenMissingTransaction() throws IOException {
        String flight = create(seed("flight"));
        String invoiceId = invoice(List.of(flight));
        JsonNode before = body(get("/invoices/" + invoiceId));

        JsonNode invalid = assertProblem(patchJson("/invoices/" + MISSING_INVOICE, "{}"), HttpStatus.BAD_REQUEST, null);
        assertThat(invalid.get("errors")).isNotEmpty();
        assertProblem(
                patchInvoice(MISSING_INVOICE, List.of(flight, flight)),
                HttpStatus.CONFLICT,
                "Transaction " + flight + " is listed more than once.");
        assertProblem(
                patchInvoice(MISSING_INVOICE, List.of("txn_missing")),
                HttpStatus.NOT_FOUND,
                "Invoice " + MISSING_INVOICE + " not found");
        assertProblem(
                patchInvoice(invoiceId, List.of(flight, "txn_missing")),
                HttpStatus.NOT_FOUND,
                "Transaction txn_missing not found");

        assertThat(body(get("/invoices/" + invoiceId))).isEqualTo(before);
    }

    @Test
    void deleteRemovesTheInvoiceAndKeepsItsTransactions() throws IOException {
        List<String> transactionIds = List.of(
                create(seed("flight")),
                create(seed("hotel")),
                create(seed("rail")),
                create(seed("trip_fee")),
                create(seed("agent_call_fee")));
        String invoiceId = invoice(transactionIds);
        sql.clear();

        delete("/invoices/" + invoiceId)
                .expectStatus()
                .isNoContent()
                .expectBody()
                .isEmpty();

        assertThat(sql.statements())
                .filteredOn(s -> s.startsWith("delete"))
                .containsExactly("delete from invoices where id=?");

        assertProblem(get("/invoices/" + invoiceId), HttpStatus.NOT_FOUND, "Invoice " + invoiceId + " not found");
        for (String transactionId : transactionIds) {
            get("/transactions/" + transactionId).expectStatus().isOk();
        }
        assertThat(count("invoices")).isZero();
        assertThat(count("invoice_lines")).isZero();
        assertThat(count("transactions")).isEqualTo(transactionIds.size());
        patchJson("/transactions/" + transactionIds.getFirst(), "{\"total\": 1}")
                .expectStatus()
                .isOk();
    }

    @Test
    void deleteKeepsTheTransactionBilledWhileAnotherInvoiceHoldsIt() throws IOException {
        String flight = create(seed("flight"));
        String deleted = invoice(List.of(flight));
        String kept = invoice(List.of(flight));

        delete("/invoices/" + deleted).expectStatus().isNoContent();

        get("/invoices/" + kept).expectStatus().isOk();
        patchJson("/transactions/" + flight, "{\"total\": 1}").expectStatus().isEqualTo(409);
    }

    @Test
    void deleteOfAMissingInvoiceReturns404() {
        assertProblem(
                delete("/invoices/" + MISSING_INVOICE),
                HttpStatus.NOT_FOUND,
                "Invoice " + MISSING_INVOICE + " not found");
    }
}
