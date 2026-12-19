package com.travel.invoicing.repository;

import com.travel.invoicing.IntegrationTest;
import com.travel.invoicing.SqlStatementRecorder;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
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
    void aTransactionOnAnInvoiceCannotBeDeletedByTheDatabase() {
        String transactionId = saveTransaction("ext_a");
        saveInvoice(transactionId);

        assertThatThrownBy(() -> transactions.deleteById(transactionId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(count("transactions")).isEqualTo(1);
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
