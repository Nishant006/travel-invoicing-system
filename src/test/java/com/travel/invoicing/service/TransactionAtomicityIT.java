package com.travel.invoicing.service;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.SqlStatementRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionAtomicityIT extends AbstractApiIT {

    @Autowired
    private SqlStatementRecorder sqlRecorder;

    @BeforeEach
    void failEveryTaxLineInsert() {
        jdbc.sql("""
                                CREATE FUNCTION test_reject_tax_line() RETURNS trigger LANGUAGE plpgsql AS $$
                                BEGIN RAISE EXCEPTION 'injected tax line failure'; END $$""").update();
        jdbc.sql("""
                                CREATE TRIGGER test_reject_tax_line BEFORE INSERT ON transaction_tax_lines
                                FOR EACH ROW EXECUTE FUNCTION test_reject_tax_line()""").update();
    }

    @AfterEach
    void removeTrigger() {
        jdbc.sql("DROP TRIGGER IF EXISTS test_reject_tax_line ON transaction_tax_lines")
                .update();
        jdbc.sql("DROP FUNCTION IF EXISTS test_reject_tax_line()").update();
    }

    @Test
    void failureAfterHeaderWriteLeavesNoRows() throws Exception {
        sqlRecorder.clear();

        JsonNode error = body(
                postJson("/transactions", seed("flight")).expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThat(error.has("message")).isFalse();
        assertThat(error.has("trace")).isFalse();
        assertThat(error.toString()).doesNotContain("injected tax line failure");

        List<String> inserts = sqlRecorder.statements().stream()
                .filter(sql -> sql.startsWith("insert"))
                .toList();
        assertThat(inserts)
                .as("header and fee lines were written before the failing tax-line insert")
                .satisfiesExactly(
                        sql -> assertThat(sql).startsWith("insert into transactions "),
                        sql -> assertThat(sql).startsWith("insert into transaction_fee_lines "),
                        sql -> assertThat(sql).startsWith("insert into transaction_tax_lines "));
        assertThat(count("transactions")).isZero();
        assertThat(count("transaction_tax_lines")).isZero();
        assertThat(count("transaction_fee_lines")).isZero();
    }
}
