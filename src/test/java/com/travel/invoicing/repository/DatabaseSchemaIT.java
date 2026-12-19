package com.travel.invoicing.repository;

import com.travel.invoicing.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class DatabaseSchemaIT {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void externalIdHasDatabaseUniqueConstraint() {
        assertThat(constraintDefinition("transactions", "uq_transactions_external_id"))
                .isEqualTo("UNIQUE (external_id)");
        assertThat(jdbc.sql("""
                                        SELECT is_nullable || ',' || character_maximum_length
                                        FROM information_schema.columns
                                        WHERE table_name = 'transactions' AND column_name = 'external_id'
                                        """).query(String.class).single()).isEqualTo("NO,255");
    }

    @Test
    void invoiceLinesCannotOrphanTransactionsAndDieWithTheirInvoice() {
        assertThat(foreignKeyDeleteActions())
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        "fk_transaction_tax_lines_transaction", "c",
                        "fk_transaction_fee_lines_transaction", "c",
                        "fk_invoice_lines_invoice", "c",
                        "fk_invoice_lines_transaction", "r",
                        "fk_invoice_line_tax_lines_line", "c",
                        "fk_invoice_line_fee_lines_line", "c",
                        "fk_invoice_tax_rollups_invoice", "c",
                        "fk_invoice_fee_rollups_invoice", "c"));
        assertThat(constraintDefinition("invoice_lines", "uq_invoice_lines_invoice_transaction"))
                .isEqualTo("UNIQUE (invoice_id, transaction_id)");
    }

    @Test
    void lookupMembershipAndListQueriesAreIndexed() {
        assertThat(indexDefinitions())
                .contains(
                        "CREATE INDEX ix_invoice_lines_transaction_id ON public.invoice_lines USING btree"
                                + " (transaction_id)",
                        "CREATE INDEX ix_transactions_created_at_id ON public.transactions USING btree"
                                + " (created_at DESC, id DESC)",
                        "CREATE INDEX ix_invoices_created_at_id ON public.invoices USING btree"
                                + " (created_at DESC, id DESC)",
                        "CREATE UNIQUE INDEX pk_transactions ON public.transactions USING btree (id)",
                        "CREATE UNIQUE INDEX pk_invoices ON public.invoices USING btree (id)");
    }

    @Test
    void lineAndRollupTablesUseCompositeOwnerPositionKeys() {
        assertThat(constraintDefinition("transaction_tax_lines", "pk_transaction_tax_lines"))
                .isEqualTo("PRIMARY KEY (transaction_id, \"position\")");
        assertThat(constraintDefinition("transaction_fee_lines", "pk_transaction_fee_lines"))
                .isEqualTo("PRIMARY KEY (transaction_id, \"position\")");
        assertThat(constraintDefinition("invoice_line_tax_lines", "pk_invoice_line_tax_lines"))
                .isEqualTo("PRIMARY KEY (invoice_line_id, \"position\")");
        assertThat(constraintDefinition("invoice_line_fee_lines", "pk_invoice_line_fee_lines"))
                .isEqualTo("PRIMARY KEY (invoice_line_id, \"position\")");
        assertThat(constraintDefinition("invoice_tax_rollups", "pk_invoice_tax_rollups"))
                .isEqualTo("PRIMARY KEY (invoice_id, \"position\")");
        assertThat(constraintDefinition("invoice_fee_rollups", "pk_invoice_fee_rollups"))
                .isEqualTo("PRIMARY KEY (invoice_id, \"position\")");
    }

    @Test
    void moneyIsExactDecimalWithDocumentedScale() {
        List<String> moneyOrRate = jdbc.sql("""
                                        SELECT table_name || '.' || column_name || '=' || numeric_precision || ',' ||
                                               numeric_scale
                                        FROM information_schema.columns
                                        WHERE table_schema = 'public' AND data_type = 'numeric'
                                        """).query(String.class).list();

        assertThat(moneyOrRate)
                .containsExactlyInAnyOrder(
                        "transactions.total=19,2",
                        "transaction_tax_lines.rate=9,6",
                        "transaction_tax_lines.amount=19,2",
                        "transaction_fee_lines.amount=19,2",
                        "invoices.grand_total=19,2",
                        "invoice_lines.total=19,2",
                        "invoice_line_tax_lines.rate=9,6",
                        "invoice_line_tax_lines.amount=19,2",
                        "invoice_line_fee_lines.amount=19,2",
                        "invoice_tax_rollups.rate=9,6",
                        "invoice_tax_rollups.amount=19,2",
                        "invoice_fee_rollups.amount=19,2");
    }

    private String constraintDefinition(String table, String constraint) {
        return jdbc.sql("""
                                SELECT pg_get_constraintdef(c.oid)
                                FROM pg_constraint c
                                WHERE c.conrelid = CAST(:table AS regclass) AND c.conname = :constraint
                                """)
                .param("table", table)
                .param("constraint", constraint)
                .query(String.class)
                .single();
    }

    private Map<String, String> foreignKeyDeleteActions() {
        return jdbc
                .sql("""
                                SELECT conname, confdeltype::text AS action
                                FROM pg_constraint
                                WHERE contype = 'f' AND connamespace = 'public'::regnamespace
                                """)
                .query((rs, row) -> Map.entry(rs.getString("conname"), rs.getString("action")))
                .list()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private List<String> indexDefinitions() {
        return jdbc.sql("SELECT indexdef FROM pg_indexes WHERE schemaname = 'public'")
                .query(String.class)
                .list();
    }
}
