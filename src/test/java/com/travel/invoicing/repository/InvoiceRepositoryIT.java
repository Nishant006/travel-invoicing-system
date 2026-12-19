package com.travel.invoicing.repository;

import com.travel.invoicing.IntegrationTest;
import com.travel.invoicing.SqlStatementRecorder;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static com.travel.invoicing.repository.PersistenceTestData.flight;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class InvoiceRepositoryIT {

    @Autowired
    InvoiceRepository invoices;

    @Autowired
    TransactionRepository transactions;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    SqlStatementRecorder sql;

    @BeforeEach
    void emptyTables() {
        jdbc.sql("TRUNCATE invoices, transactions CASCADE").update();
    }

    @Test
    void snapshotLinesRoundTripInOrderWithExactDecimals() {
        String second = saveTransaction("ext_b");
        String first = saveTransaction("ext_a");
        String invoiceId = saveInvoice(second, first);

        tx.executeWithoutResult(s -> {
            InvoiceEntity invoice = invoices.findById(invoiceId).orElseThrow();
            assertThat(invoice.getId()).matches("inv_[0-9a-f-]{36}");
            assertThat(invoice.getLines())
                    .extracting(InvoiceLineEmbeddable::transactionId)
                    .containsExactly(second, first);
            InvoiceLineEmbeddable line = invoice.getLines().get(0);
            assertThat(line.externalId()).isEqualTo("ext_b");
            assertThat(line.total()).isEqualTo(new BigDecimal("220.00"));
            assertThat(line.metadata()).contains("220.00");
            TransactionEntity source = transactions.findById(second).orElseThrow();
            assertThat(line.taxLines()).containsExactlyElementsOf(source.getTaxLines());
            assertThat(line.feeLines()).containsExactlyElementsOf(source.getFeeLines());
            assertThat(line.taxLines())
                    .extracting(TaxLineEmbeddable::amount)
                    .containsExactly(new BigDecimal("15.40"), new BigDecimal("12.00"));
            assertThat(line.feeLines()).extracting(FeeLineEmbeddable::amount).containsExactly(new BigDecimal("25.00"));
            assertThat(invoice.getGrandTotal()).isEqualTo(new BigDecimal("440.00"));
            assertThat(invoice.getCreatedAt()).isNotNull();
        });
    }

    @Test
    void snapshotIsACopyNotALiveJoin() {
        String transactionId = saveTransaction("ext_a");
        String invoiceId = saveInvoice(transactionId);

        jdbc.sql("UPDATE transactions SET total = 999.00 WHERE id = :id")
                .param("id", transactionId)
                .update();
        jdbc.sql("UPDATE transaction_tax_lines SET amount = 1.00 WHERE transaction_id = :id")
                .param("id", transactionId)
                .update();

        tx.executeWithoutResult(s -> {
            InvoiceLineEmbeddable line =
                    invoices.findById(invoiceId).orElseThrow().getLines().get(0);
            assertThat(line.total()).isEqualTo(new BigDecimal("220.00"));
            assertThat(line.taxLines().get(0).amount()).isEqualTo(new BigDecimal("15.40"));
        });
    }

    @Test
    void replacingTheSnapshotWithReorderedTransactionsRewritesTheLines() {
        String first = saveTransaction("ext_a");
        String second = saveTransaction("ext_b");
        String invoiceId = saveInvoice(first, second);

        tx.executeWithoutResult(s -> {
            InvoiceEntity invoice = invoices.findForUpdateById(invoiceId).orElseThrow();
            invoice.replaceSnapshot("EUR", new BigDecimal("440.00"), snapshots(second, first));
        });

        assertThat(jdbc.sql("SELECT position || ':' || transaction_id FROM invoice_lines ORDER BY position")
                        .query(String.class)
                        .list())
                .containsExactly("0:" + second, "1:" + first);
    }

    @Test
    void onAnyInvoiceIsAnIndexedExistsQuery() {
        String invoiced = saveTransaction("ext_a");
        saveInvoice(invoiced);
        String free = saveTransaction("ext_free");
        sql.clear();

        assertThat(invoices.existsByLinesTransactionId(invoiced)).isTrue();
        assertThat(invoices.existsByLinesTransactionId(free)).isFalse();

        String query = sql.statements().get(0);
        assertThat(query).contains("transaction_id=?").contains("fetch first ? rows only");
        String plan = tx.execute(s -> {
            jdbc.sql("SET LOCAL enable_seqscan = off").update();
            return String.join(
                    "\n",
                    jdbc.sql("EXPLAIN "
                                    + query.replaceFirst("\\?", "'" + invoiced + "'")
                                            .replaceFirst("\\?", "1"))
                            .query(String.class)
                            .list());
        });
        assertThat(plan).contains("uq_invoice_lines_transaction_invoice");
    }

    @Test
    void deletingAnInvoiceKeepsItsTransactions() {
        String invoiceId = saveInvoice(saveTransaction("ext_a"));

        invoices.deleteById(invoiceId);

        assertThat(count("invoices") + count("invoice_lines")).isZero();
        assertThat(count("transactions")).isEqualTo(1);
        assertThat(count("transaction_tax_lines")).isEqualTo(2);
    }

    @Test
    void aTransactionOnAnInvoiceCannotBeDeletedByTheDatabase() {
        String transactionId = saveTransaction("ext_a");
        saveInvoice(transactionId);

        assertThatThrownBy(() -> transactions.deleteById(transactionId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(count("transactions")).isEqualTo(1);
    }

    @Test
    void invoicePagesAndLocksAreBounded() {
        String older = saveInvoice(saveTransaction("ext_a"));
        String newer = saveInvoice(saveTransaction("ext_b"));
        sql.clear();

        assertThat(invoices.findPage(0, 1).getContent())
                .extracting(InvoiceEntity::getId)
                .containsExactly(newer);
        assertThat(invoices.findPage(1, 1).hasNext()).isFalse();
        tx.executeWithoutResult(s -> invoices.findForUpdateById(older));

        assertThat(sql.statements().subList(0, 2))
                .allMatch(s -> s.contains("order by ie1_0.created_at desc,ie1_0.id desc"))
                .allMatch(s -> s.contains("fetch first ? rows only"));
        assertThat(sql.statements().get(2)).matches(".* for (no key )?update.*");
    }

    private String saveTransaction(String externalId) {
        return transactions.save(flight(externalId, "EUR")).getId();
    }

    private String saveInvoice(String... transactionIds) {
        return tx.execute(s -> {
            List<InvoiceLineEmbeddable> lines = snapshots(transactionIds);
            BigDecimal grandTotal =
                    lines.stream().map(InvoiceLineEmbeddable::total).reduce(BigDecimal.ZERO, BigDecimal::add);
            return invoices.save(new InvoiceEntity("EUR", grandTotal, lines)).getId();
        });
    }

    private List<InvoiceLineEmbeddable> snapshots(String... transactionIds) {
        return Stream.of(transactionIds)
                .map(id -> transactions.findById(id).orElseThrow())
                .map(InvoiceLineEmbeddable::snapshotOf)
                .toList();
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
