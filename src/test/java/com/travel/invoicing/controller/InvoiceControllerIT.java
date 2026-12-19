package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.SqlStatementRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceControllerIT extends AbstractApiIT {

    private static final List<String> TRIP_KEYS = List.of("flight", "hotel", "rail", "trip_fee", "agent_call_fee");

    @Autowired
    SqlStatementRecorder sql;

    private static List<String> names(JsonNode node) {
        return node.propertyStream().map(Map.Entry::getKey).toList();
    }

    private static BigDecimal decimal(JsonNode node) {
        return node.decimalValue();
    }

    private JsonNode expectedInvoice() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/task-b/expected-invoice.json")) {
            assertThat(stream).isNotNull();
            return mapper.readTree(stream);
        }
    }

    private List<String> createTrip() throws IOException {
        List<String> ids = new ArrayList<>();
        for (String key : TRIP_KEYS) {
            ids.add(create(seed(key)));
        }
        return ids;
    }

    private RestTestClient.ResponseSpec createInvoice(List<String> ids) {
        return postJson("/invoices", Map.of("transaction_ids", ids));
    }

    private JsonNode assertProblem(RestTestClient.ResponseSpec response, HttpStatus status, String detail) {
        response.expectStatus().isEqualTo(status).expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
        JsonNode problem = body(response);
        assertThat(problem.get("status").asInt()).isEqualTo(status.value());
        if (detail != null) {
            assertThat(problem.get("detail").asString()).isEqualTo(detail);
        }
        return problem;
    }

    @Test
    void tripInvoiceMatchesTheExpectedInvoice() throws IOException {
        List<String> ids = createTrip();
        JsonNode expected = expectedInvoice();

        RestTestClient.ResponseSpec response = createInvoice(ids);

        response.expectStatus().isCreated().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode invoice = body(response);
        assertThat(invoice.get("id").asString()).startsWith("inv_");
        assertThat(invoice.get("currency").asString())
                .isEqualTo(expected.get("currency").asString());
        assertThat(invoice.get("created_at").isString()).isTrue();

        JsonNode totals = invoice.get("totals");
        assertThat(names(totals)).containsExactlyElementsOf(names(expected.get("totals")));
        expected.get("totals")
                .propertyStream()
                .forEach(entry -> assertThat(decimal(totals.get(entry.getKey())))
                        .isEqualByComparingTo(decimal(entry.getValue())));

        assertThat(invoice.get("tax_rollup")).hasSameSizeAs(expected.get("tax_rollup_example"));
        for (int i = 0; i < expected.get("tax_rollup_example").size(); i++) {
            JsonNode actualTax = invoice.get("tax_rollup").get(i);
            JsonNode expectedTax = expected.get("tax_rollup_example").get(i);
            assertThat(names(actualTax)).containsExactlyElementsOf(names(expectedTax));
            assertThat(actualTax.get("name").asString())
                    .isEqualTo(expectedTax.get("name").asString());
            assertThat(decimal(actualTax.get("amount"))).isEqualByComparingTo(decimal(expectedTax.get("amount")));
            if (expectedTax.has("rate")) {
                assertThat(decimal(actualTax.get("rate"))).isEqualByComparingTo(decimal(expectedTax.get("rate")));
            }
        }

        assertThat(invoice.get("fee_rollup")).hasSameSizeAs(expected.get("fee_rollup_example"));
        for (int i = 0; i < expected.get("fee_rollup_example").size(); i++) {
            JsonNode actualFee = invoice.get("fee_rollup").get(i);
            JsonNode expectedFee = expected.get("fee_rollup_example").get(i);
            assertThat(actualFee.get("name").asString())
                    .isEqualTo(expectedFee.get("name").asString());
            assertThat(decimal(actualFee.get("amount"))).isEqualByComparingTo(decimal(expectedFee.get("amount")));
        }

        JsonNode lines = invoice.get("lines");
        assertThat(lines.size())
                .isGreaterThanOrEqualTo(expected.get("line_count_minimum").asInt());
        assertThat(lines.valueStream().map(line -> line.get("transaction_id").asString()))
                .containsExactlyElementsOf(ids);
        assertThat(lines.valueStream().map(line -> line.get("type").asString()).distinct())
                .containsExactlyElementsOf(expected.get("transaction_types_included")
                        .valueStream()
                        .map(JsonNode::asString)
                        .toList());
        assertThat(lines.get(0).get("metadata").get("coupons").get(0).has("flight_number"))
                .isTrue();
        assertThat(lines.get(1).get("metadata").has("name")).isTrue();
        assertThat(lines.get(1).get("metadata").has("address")).isTrue();
        assertThat(lines.get(2).get("metadata").get("legs").isArray()).isTrue();
        assertThat(lines.valueStream()
                        .skip(3)
                        .map(line -> line.get("metadata").get("fee_kind").asString()))
                .containsExactlyElementsOf(expected.get("navan_fee_kinds_included")
                        .valueStream()
                        .map(JsonNode::asString)
                        .toList());

        assertThat(body(get("/invoices/" + invoice.get("id").asString()))).isEqualTo(invoice);
    }

    @Test
    void createLocksTheTransactionsAndBatchesTheirLinesWithoutPerIdQueries() throws IOException {
        List<String> ids = createTrip();
        sql.clear();

        createInvoice(ids).expectStatus().isCreated();

        assertThat(sql.statements())
                .satisfiesExactly(
                        lock -> assertThat(lock).contains("from transactions").contains("for no key update"),
                        taxLines -> assertThat(taxLines)
                                .contains("from transaction_tax_lines")
                                .contains("= any (?)"),
                        feeLines -> assertThat(feeLines)
                                .contains("from transaction_fee_lines")
                                .contains("= any (?)"),
                        invoice -> assertThat(invoice).startsWith("insert into invoices"),
                        lines -> assertThat(lines).startsWith("insert into invoice_lines"));
    }

    @Test
    void singleTransactionInvoiceReturns201WithLocation() throws IOException {
        String id = create(seed("hotel"));

        RestTestClient.ResponseSpec response = postJson("/invoices", Map.of("transaction_id", id));

        response.expectStatus().isCreated();
        JsonNode invoice = body(response);
        response.expectHeader()
                .valueEquals(
                        HttpHeaders.LOCATION,
                        baseUrl() + "/invoices/" + invoice.get("id").asString());
        assertThat(invoice.get("lines")).hasSize(1);
        assertThat(invoice.get("lines").get(0).get("transaction_id").asString()).isEqualTo(id);
        assertThat(names(invoice.get("totals"))).containsExactly("hotel", "grand_total");
        assertThat(invoice.get("fee_rollup")).isEmpty();
    }

    @Test
    void invoiceKeepsItsSnapshotAfterTheTransactionTotalChanges() throws IOException {
        String flightId = create(seed("flight"));
        String invoiceId = body(postJson("/invoices", Map.of("transaction_id", flightId)))
                .get("id")
                .asString();

        jdbc.sql("UPDATE transactions SET total = 999.99 WHERE id = ?")
                .param(flightId)
                .update();

        JsonNode invoice = body(get("/invoices/" + invoiceId).expectStatus().isOk());
        assertThat(decimal(invoice.get("totals").get("flight"))).isEqualByComparingTo("220.00");
        assertThat(decimal(invoice.get("lines").get(0).get("total"))).isEqualByComparingTo("220.00");
        assertThat(decimal(invoice.get("totals").get("grand_total"))).isEqualByComparingTo("220.00");
    }

    @Test
    void mixedCurrenciesReturn409AndStoreNothing() throws IOException {
        String eur = create(seed("flight"));
        String usd = create(seed("rail").put("external_id", "rail-usd").put("currency", "USD"));

        assertProblem(
                createInvoice(List.of(eur, usd)),
                HttpStatus.CONFLICT,
                "Transactions on one invoice must share a currency; found EUR, USD.");
        assertThat(count("invoices")).isZero();
    }

    @Test
    void missingTransactionReturns404ForTheFirstMissingIdInRequestOrder() throws IOException {
        String flight = create(seed("flight"));

        assertProblem(
                createInvoice(List.of(flight, "txn_missing_b", "txn_missing_a")),
                HttpStatus.NOT_FOUND,
                "Transaction txn_missing_b not found");
        assertThat(count("invoices")).isZero();
    }

    @Test
    void repeatedTransactionIdReturns409() throws IOException {
        String flight = create(seed("flight"));

        assertProblem(
                createInvoice(List.of(flight, flight)),
                HttpStatus.CONFLICT,
                "Transaction " + flight + " is listed more than once.");
        assertThat(count("invoices")).isZero();
    }

    @Test
    void repeatedIdTakesPrecedenceOverMissingAndMissingOverCurrency() throws IOException {
        String eur = create(seed("flight"));
        String usd = create(seed("rail").put("external_id", "rail-usd").put("currency", "USD"));

        assertProblem(
                createInvoice(List.of("txn_missing", eur, eur)),
                HttpStatus.CONFLICT,
                "Transaction " + eur + " is listed more than once.");
        assertProblem(
                createInvoice(List.of(eur, usd, "txn_missing")),
                HttpStatus.NOT_FOUND,
                "Transaction txn_missing not found");
    }

    @Test
    void invalidSelectionShapesReturn400() {
        List<String> bodies = List.of(
                "{}",
                "{\"transaction_id\":\"txn_a\",\"transaction_ids\":[\"txn_b\"]}",
                "{\"transaction_ids\":[]}",
                "{\"transaction_id\":\"  \"}",
                "{\"transaction_ids\":[\"txn_a\",\" \"]}");

        for (String requestBody : bodies) {
            JsonNode problem = assertProblem(postJson("/invoices", requestBody), HttpStatus.BAD_REQUEST, null);
            assertThat(problem.get("errors")).as(requestBody).isNotEmpty();
        }
        assertThat(count("invoices")).isZero();
    }

    @Test
    void grandTotalAboveTheSupportedRangeReturns400AndStoresNothing() throws IOException {
        BigDecimal max = new BigDecimal("99999999999999999.99");
        String first = create(seed("trip_fee").put("external_id", "fee-max-1").put("total", max));
        String second = create(seed("trip_fee").put("external_id", "fee-max-2").put("total", max));

        assertProblem(
                createInvoice(List.of(first, second)),
                HttpStatus.BAD_REQUEST,
                "Invoice total exceeds supported range.");
        assertThat(count("invoices")).isZero();
    }

    @Test
    void getMissingInvoiceReturns404Problem() {
        assertProblem(get("/invoices/inv_missing"), HttpStatus.NOT_FOUND, "Invoice inv_missing not found");
    }

    @Test
    void getReadsOnlyTheInvoiceTables() throws IOException {
        String id = body(createInvoice(createTrip())).get("id").asString();
        sql.clear();

        get("/invoices/" + id).expectStatus().isOk();

        assertThat(sql.statements())
                .hasSize(2)
                .allSatisfy(statement -> assertThat(statement).doesNotContain("from transactions"));
        assertThat(sql.statements().get(0)).contains("from invoices");
        assertThat(sql.statements().get(1)).contains("from invoice_lines");
    }
}
