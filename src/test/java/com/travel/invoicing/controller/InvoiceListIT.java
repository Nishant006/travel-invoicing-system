package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.SqlStatementRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceListIT extends AbstractApiIT {

    private static final int STORED_INVOICES = 51;

    @Autowired
    SqlStatementRecorder sql;

    private static List<String> ids(JsonNode page) {
        return page.get("items")
                .valueStream()
                .map(item -> item.get("id").asString())
                .toList();
    }

    @Test
    void listIsPaginatedWithDefaultLimit50AndOffset() throws IOException {
        String flight = create(seed("flight"));
        for (int i = 0; i < STORED_INVOICES; i++) {
            postJson("/invoices", Map.of("transaction_id", flight))
                    .expectStatus()
                    .isCreated();
        }
        List<String> newestFirst = jdbc.sql("SELECT id FROM invoices ORDER BY created_at DESC, id DESC")
                .query(String.class)
                .list();
        sql.clear();

        RestTestClient.ResponseSpec response = get("/invoices");

        response.expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode first = body(response);
        assertThat(first.get("limit").asInt()).isEqualTo(50);
        assertThat(first.get("offset").asInt()).isZero();
        assertThat(first.get("has_more").asBoolean()).isTrue();
        assertThat(ids(first)).containsExactlyElementsOf(newestFirst.subList(0, 50));
        JsonNode item = first.get("items").get(0);
        assertThat(item.propertyNames()).containsExactlyInAnyOrder("id", "currency", "grand_total", "created_at");
        assertThat(item.get("currency").asString()).isEqualTo("EUR");
        assertThat(item.get("grand_total").decimalValue()).isEqualByComparingTo("220.00");
        assertThat(sql.statements())
                .singleElement()
                .satisfies(statement -> assertThat(statement)
                        .startsWith("select")
                        .contains("from invoices")
                        .contains("fetch first ? rows only")
                        .doesNotContain("count(")
                        .doesNotContain("invoice_lines"));

        JsonNode second = body(get("/invoices?offset=50"));
        assertThat(second.get("has_more").asBoolean()).isFalse();
        List<String> all = new ArrayList<>(ids(first));
        all.addAll(ids(second));
        assertThat(all).containsExactlyElementsOf(newestFirst);
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "limit=1000|limit: must be less than or equal to 100",
                "limit=0|limit: must be greater than or equal to 1",
                "offset=-1|offset: must be greater than or equal to 0"
            })
    void outOfRangeParametersAreRejected(String query, String error) {
        JsonNode problem = assertProblem(get("/invoices?" + query), HttpStatus.BAD_REQUEST, "Invalid request content.");

        assertThat(errors(problem)).containsExactly(error);
    }
}
