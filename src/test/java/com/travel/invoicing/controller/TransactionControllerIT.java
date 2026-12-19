package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionControllerIT extends AbstractApiIT {

    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    private static List<String> errors(JsonNode problem) {
        return problem.get("errors")
                .valueStream()
                .map(error -> error.get("field").asString() + ": "
                        + error.get("detail").asString())
                .toList();
    }

    @Test
    void createsEverySeedTypeAndGetReturnsItsStructuredMetadata() throws Exception {
        JsonNode flight = createAndGet("flight");
        assertThat(flight.get("metadata")
                        .get("coupons")
                        .get(0)
                        .get("flight_number")
                        .asString())
                .isEqualTo(seed("flight")
                        .get("metadata")
                        .get("coupons")
                        .get(0)
                        .get("flight_number")
                        .asString());

        JsonNode hotel = createAndGet("hotel");
        assertThat(hotel.get("metadata").get("name").asString()).isNotBlank();
        assertThat(hotel.get("metadata").get("address"))
                .isEqualTo(seed("hotel").get("metadata").get("address"));

        JsonNode rail = createAndGet("rail");
        assertThat(rail.get("metadata").get("legs").size()).isEqualTo(2);

        assertThat(createAndGet("trip_fee").get("metadata").get("fee_kind").asString())
                .isEqualTo("trip_fee");
        assertThat(createAndGet("agent_call_fee")
                        .get("metadata")
                        .get("fee_kind")
                        .asString())
                .isEqualTo("agent_call_fee");

        assertThat(count("transactions")).isEqualTo(5);
        assertThat(count("transaction_tax_lines")).isEqualTo(2);
        assertThat(count("transaction_fee_lines")).isEqualTo(2);
    }

    @Test
    void createReturns201WithLocationAndTheStoredRecord() throws Exception {
        ObjectNode request = seed("flight");
        RestTestClient.ResponseSpec response = postJson("/transactions", request);
        response.expectStatus().isCreated().expectHeader().contentType(MediaType.APPLICATION_JSON);

        EntityExchangeResult<String> raw = response.returnResult(String.class);
        JsonNode created = mapper.readTree(raw.getResponseBody());
        String id = created.get("id").asString();
        assertThat(id).startsWith("txn_");
        assertThat(raw.getResponseHeaders().getLocation()).hasToString(baseUrl() + "/transactions/" + id);

        assertThat(raw.getResponseBody())
                .contains("\"total\":220.00")
                .contains("\"amount\":15.00")
                .contains("\"amount\":25.00")
                .doesNotContain("\"rate\"")
                .doesNotContain("updated_at");
        assertThat(created.get("type").asString()).isEqualTo("flight");
        assertThat(created.get("external_id").asString()).isEqualTo("flight-TXL-LHR-2026-03-11");
        assertThat(created.get("currency").asString()).isEqualTo("EUR");
        assertThat(created.get("occurred_at").asString()).isEqualTo("2026-03-11T06:40:00Z");
        assertThat(created.get("tax_lines").get(0).get("name").asString()).isEqualTo("Airport tax");
        assertThat(created.get("fee_lines").get(0).get("name").asString()).isEqualTo("YQ");
        assertThat(created.get("metadata")).isEqualTo(request.get("metadata"));
        assertThat(created.get("created_at").asString()).isNotBlank();

        RestTestClient.ResponseSpec fetched = get("/transactions/" + id);
        fetched.expectStatus().isOk();
        assertThat(body(fetched)).isEqualTo(created);
    }

    @Test
    void taxRateIsReturnedWithoutTrailingZeros() throws Exception {
        ObjectNode request = seed("hotel");
        String created =
                postJson("/transactions", request).returnResult(String.class).getResponseBody();
        String id = mapper.readTree(created).get("id").asString();

        String fetched = get("/transactions/" + id).returnResult(String.class).getResponseBody();
        BigDecimal expectedRate =
                request.get("tax_lines").get(0).get("rate").decimalValue().stripTrailingZeros();
        assertThat(mapper.readTree(fetched).get("tax_lines").get(0).get("rate").decimalValue())
                .isEqualByComparingTo(expectedRate);
        assertThat(fetched).contains("\"rate\":" + expectedRate.toPlainString() + ",");
    }

    @Test
    void duplicateExternalIdReturns409WithTheExistingIdAndKeepsOneRow() throws Exception {
        String id = body(postJson("/transactions", seed("flight"))).get("id").asString();

        RestTestClient.ResponseSpec again = postJson("/transactions", seed("flight"));
        again.expectStatus().isEqualTo(HttpStatus.CONFLICT).expectHeader().contentType(PROBLEM_JSON);
        JsonNode problem = body(again);
        assertThat(problem.get("existing_id").asString()).isEqualTo(id);
        assertThat(problem.get("status").asInt()).isEqualTo(409);

        RestTestClient.ResponseSpec fixture = postJson("/transactions", seed("duplicate_flight"));
        fixture.expectStatus().isEqualTo(HttpStatus.CONFLICT);
        assertThat(body(fixture).get("existing_id").asString()).isEqualTo(id);

        ObjectNode differentBody = seed("flight").put("total", 999.99).put("currency", "USD");
        RestTestClient.ResponseSpec changed = postJson("/transactions", differentBody);
        changed.expectStatus().isEqualTo(HttpStatus.CONFLICT);
        assertThat(body(changed).get("existing_id").asString()).isEqualTo(id);

        assertThat(count("transactions")).isEqualTo(1);
        assertThat(count("transaction_tax_lines")).isEqualTo(1);
        assertThat(count("transaction_fee_lines")).isEqualTo(1);
        assertThat(body(get("/transactions/" + id)).get("total").decimalValue()).isEqualByComparingTo("220.00");
    }

    @Test
    void getMissingTransactionReturns404Problem() {
        RestTestClient.ResponseSpec response = get("/transactions/txn_missing");
        response.expectStatus()
                .isNotFound()
                .expectHeader()
                .contentType(PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(404)
                .jsonPath("$.type")
                .doesNotExist()
                .jsonPath("$.detail")
                .isEqualTo("Transaction txn_missing not found")
                .jsonPath("$.instance")
                .isEqualTo("/transactions/txn_missing");
    }

    @Test
    void unknownTypeIsRejected() throws Exception {
        JsonNode problem = assertRejected(seed("flight").put("type", "train"));
        assertThat(problem.get("detail").asString())
                .isEqualTo("Invalid value for 'type': must be one of flight, hotel, rail, navan_fee.");
    }

    @Test
    void unknownFeeKindIsRejected() throws Exception {
        ObjectNode request = seed("trip_fee");
        ((ObjectNode) request.get("metadata")).put("fee_kind", "lounge_fee");
        JsonNode problem = assertRejected(request);
        assertThat(problem.get("detail").asString())
                .isEqualTo("Invalid value for 'metadata.fee_kind': must be one of trip_fee, agent_call_fee.");
    }

    @Test
    void missingRequiredFieldsAreListed() throws Exception {
        ObjectNode request = seed("hotel");
        request.remove("currency");
        request.remove("tax_lines");
        ((ObjectNode) request.get("metadata")).remove("name");
        ((ObjectNode) request.get("metadata").get("address")).remove("city");

        JsonNode problem = assertRejected(request);
        assertThat(problem.get("detail").asString()).isEqualTo("Invalid request content.");
        assertThat(errors(problem))
                .containsExactly(
                        "currency: must not be null",
                        "metadata.address.city: must not be blank",
                        "metadata.name: must not be blank",
                        "taxLines: must not be null");
    }

    @Test
    void amountWithMoreThanTwoDecimalPlacesIsRejected() throws Exception {
        ObjectNode request = seed("flight");
        ((ObjectNode) request.get("tax_lines").get(0)).put("amount", 15.005);
        assertThat(errors(assertRejected(request)))
                .containsExactly("taxLines[0].amount: must have at most 17 integer digits and 2 decimal places");
    }

    @Test
    void negativeTotalIsRejected() throws Exception {
        JsonNode problem = assertRejected(seed("flight").put("total", -1));
        assertThat(errors(problem)).singleElement().asString().startsWith("total: ");
    }

    @Test
    void hotelCheckOutNotAfterCheckInIsRejected() throws Exception {
        ObjectNode request = seed("hotel");
        ObjectNode metadata = (ObjectNode) request.get("metadata");
        metadata.put("check_out", metadata.get("check_in").asString());
        assertThat(errors(assertRejected(request)))
                .containsExactly("metadata.checkOutAfterCheckIn: check_out must be after check_in");
    }

    @Test
    void wrongJsonTypeNamesTheField() throws Exception {
        JsonNode problem = assertRejected(seed("flight").put("total", "220.00"));
        assertThat(problem.get("detail").asString()).isEqualTo("Invalid value for 'total'.");
    }

    @Test
    void malformedJsonIsRejected() {
        JsonNode problem = json(postJson("/transactions", "{\"type\":"), mapper);
        assertThat(problem.get("status").asInt()).isEqualTo(400);
        assertThat(problem.get("detail").asString()).isEqualTo("Failed to read request.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"external_id", "metadata"})
    void nulCharacterIsRejectedAndNothingIsStored(String target) throws Exception {
        ObjectNode request = seed("flight");
        if (target.equals("external_id")) {
            request.put("external_id", "flight\u0000x");
        } else {
            ((ObjectNode) request.get("metadata")).put("origin", "TX\u0000L");
        }
        JsonNode problem = assertRejected(request);
        assertThat(problem.get("detail").asString())
                .isEqualTo("Request contains a NUL character, which cannot be stored.");
    }

    private JsonNode createAndGet(String seedKey) throws Exception {
        ObjectNode request = seed(seedKey);
        RestTestClient.ResponseSpec created = postJson("/transactions", request);
        created.expectStatus().isCreated();
        String id = body(created).get("id").asString();

        RestTestClient.ResponseSpec fetched = get("/transactions/" + id);
        fetched.expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode transaction = body(fetched);
        assertThat(transaction.get("type").asString())
                .isEqualTo(request.get("type").asString());
        assertThat(transaction.get("metadata")).isEqualTo(request.get("metadata"));
        assertThat(transaction.get("metadata").isEmpty()).isFalse();
        assertThat(transaction.get("tax_lines").size())
                .isEqualTo(request.get("tax_lines").size());
        assertThat(transaction.get("fee_lines").size())
                .isEqualTo(request.get("fee_lines").size());
        return transaction;
    }

    private JsonNode assertRejected(Object request) {
        RestTestClient.ResponseSpec response = postJson("/transactions", request);
        response.expectStatus().isBadRequest().expectHeader().contentType(PROBLEM_JSON);
        JsonNode problem = body(response);
        assertThat(problem.has("type"))
                .as("RFC 9457 §3.1.1: absent type means about:blank")
                .isFalse();
        assertThat(problem.get("title").asString()).isEqualTo("Bad Request");
        assertThat(problem.get("instance").asString()).isEqualTo("/transactions");
        assertThat(count("transactions")).isZero();
        assertThat(count("transaction_tax_lines")).isZero();
        assertThat(count("transaction_fee_lines")).isZero();
        return problem;
    }
}
