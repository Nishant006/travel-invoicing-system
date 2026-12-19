package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.SqlStatementRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionListIT extends AbstractApiIT {

    private static final int STORED_TRANSACTIONS = 55;

    @Autowired
    SqlStatementRecorder sql;

    private static List<String> ids(JsonNode page) {
        return page.get("items")
                .valueStream()
                .map(item -> item.get("id").asString())
                .toList();
    }

    @Test
    void listIsPaginatedWithDefaultLimit50AndOffset() throws Exception {
        for (int i = 0; i < STORED_TRANSACTIONS; i++) {
            ObjectNode request = seed("flight");
            create(request.put("external_id", "PNR-" + i));
        }
        List<String> newestFirst = jdbc.sql("SELECT id FROM transactions ORDER BY created_at DESC, id DESC")
                .query(String.class)
                .list();
        sql.clear();

        RestTestClient.ResponseSpec response = get("/transactions");

        response.expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode first = body(response);
        assertThat(first.get("limit").asInt()).isEqualTo(50);
        assertThat(first.get("offset").asInt()).isZero();
        assertThat(first.get("has_more").asBoolean()).isTrue();
        assertThat(ids(first)).containsExactlyElementsOf(newestFirst.subList(0, 50));
        assertThat(first.get("items").get(0).propertyNames())
                .containsExactlyInAnyOrder(
                        "id", "type", "external_id", "currency", "occurred_at", "total", "created_at");
        assertThat(sql.statements())
                .singleElement()
                .satisfies(statement -> assertThat(statement)
                        .startsWith("select")
                        .contains("from transactions")
                        .contains("fetch first ? rows only")
                        .doesNotContain("count(")
                        .doesNotContain("transaction_tax_lines")
                        .doesNotContain("transaction_fee_lines"));

        JsonNode second = body(get("/transactions?offset=50"));
        assertThat(second.get("has_more").asBoolean()).isFalse();
        List<String> all = new ArrayList<>(ids(first));
        all.addAll(ids(second));
        assertThat(all).containsExactlyElementsOf(newestFirst);

        JsonNode exact = body(get("/transactions?limit=5&offset=50"));
        assertThat(ids(exact)).containsExactlyElementsOf(newestFirst.subList(50, 55));
        assertThat(exact.get("has_more").asBoolean()).isFalse();

        assertThat(ids(body(get("/transactions?limit=100")))).hasSize(STORED_TRANSACTIONS);
    }

    @Test
    void emptyTableReturnsAnEmptyPage() {
        JsonNode page = body(get("/transactions"));

        assertThat(page.get("items").isEmpty()).isTrue();
        assertThat(page.get("has_more").asBoolean()).isFalse();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "limit=1000|limit: must be less than or equal to 100",
                "limit=101|limit: must be less than or equal to 100",
                "limit=0|limit: must be greater than or equal to 1",
                "offset=-1|offset: must be greater than or equal to 0"
            })
    void outOfRangeParametersAreRejected(String query, String error) {
        RestTestClient.ResponseSpec response = get("/transactions?" + query);

        response.expectStatus().isBadRequest().expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
        JsonNode problem = body(response);
        assertThat(problem.get("detail").asString()).isEqualTo("Invalid request content.");
        assertThat(errors(problem)).containsExactly(error);
    }

    @Test
    void nonNumericLimitKeepsTheFrameworkDefaultError() {
        get("/transactions?limit=abc")
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_JSON);
    }
}
