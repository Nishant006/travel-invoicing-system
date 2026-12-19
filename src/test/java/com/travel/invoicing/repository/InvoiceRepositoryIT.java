package com.travel.invoicing.repository;

import static com.travel.invoicing.repository.PersistenceTestData.flight;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.travel.invoicing.IntegrationTest;
import com.travel.invoicing.SqlStatementRecorder;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEntity;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** T3.4 / T3.5 / T3.6: invoice snapshot mapping and queries against real PostgreSQL. */
@IntegrationTest
class InvoiceRepositoryIT {

  @Autowired InvoiceRepository invoices;
  @Autowired TransactionRepository transactions;
  @Autowired TransactionTemplate tx;
  @Autowired JdbcClient jdbc;
  @Autowired SqlStatementRecorder sql;

  @BeforeEach
  void emptyTables() {
    jdbc.sql("TRUNCATE invoices, transactions CASCADE").update();
  }

  @Test
  void snapshotLinesAndRollupsRoundTripInOrder() {
    saveInvoice("inv_1", "txn_b", "txn_a");

    tx.executeWithoutResult(
        s -> {
          var invoice = invoices.findById("inv_1").orElseThrow();
          assertThat(invoice.getLines())
              .extracting(InvoiceLineEntity::getTransactionId)
              .containsExactly("txn_b", "txn_a");
          var line = invoice.getLines().get(0);
          assertThat(line.getId()).isNotNull();
          assertThat(line.getExternalId()).isEqualTo("ext_txn_b");
          assertThat(line.getTotal()).isEqualTo(new BigDecimal("220.00"));
          assertThat(line.getMetadata()).contains("220.00");
          assertThat(line.getTaxLines())
              .extracting(TaxLineEmbeddable::name)
              .containsExactly("VAT", "Airport tax");
          assertThat(line.getFeeLines()).extracting(FeeLineEmbeddable::name).containsExactly("YQ");
          assertThat(invoice.getTaxRollup())
              .extracting(TaxLineEmbeddable::name)
              .containsExactly("VAT", "Airport tax");
          assertThat(invoice.getFeeRollup())
              .extracting(FeeLineEmbeddable::name)
              .containsExactly("YQ");
          assertThat(invoice.getGrandTotal()).isEqualTo(new BigDecimal("440.00"));
          assertThat(invoice.getCreatedAt()).isEqualTo(invoice.getUpdatedAt());
        });
  }

  @Test
  void snapshotIsACopyNotALiveJoin() {
    saveInvoice("inv_1", "txn_a");

    jdbc.sql("UPDATE transactions SET total = 999.00 WHERE id = 'txn_a'").update();
    jdbc.sql("UPDATE transaction_tax_lines SET amount = 1.00 WHERE transaction_id = 'txn_a'")
        .update();

    tx.executeWithoutResult(
        s -> {
          var line = invoices.findById("inv_1").orElseThrow().getLines().get(0);
          assertThat(line.getTotal()).isEqualTo(new BigDecimal("220.00"));
          assertThat(line.getTaxLines().get(0).amount()).isEqualTo(new BigDecimal("15.40"));
        });
  }

  @Test
  void rebuildingTheSnapshotWithTheSameTransactionReplacesItsLine() {
    saveInvoice("inv_1", "txn_a");

    tx.executeWithoutResult(
        s -> {
          var invoice = invoices.findForUpdateById("inv_1").orElseThrow();
          var transaction = transactions.findById("txn_a").orElseThrow();
          invoices.rebuildSnapshot(
              invoice,
              "EUR",
              transaction.getTotal(),
              List.of(InvoiceLineEntity.snapshotOf(0, transaction)),
              List.of(),
              List.of());
        });

    assertThat(count("invoice_lines")).isEqualTo(1);
    assertThat(count("invoice_tax_rollups") + count("invoice_fee_rollups")).isZero();
  }

  @Test
  void onAnyInvoiceIsAnIndexedExistsQuery() {
    saveInvoice("inv_1", "txn_a");
    transactions.save(flight("txn_free", "ext_free", "EUR"));
    sql.clear();

    assertThat(invoices.existsByLinesTransactionId("txn_a")).isTrue();
    assertThat(invoices.existsByLinesTransactionId("txn_free")).isFalse();

    var query = sql.statements().get(0);
    assertThat(query).contains("transaction_id=?").contains("fetch first ? rows only");
    var plan =
        tx.execute(
            s -> {
              jdbc.sql("SET LOCAL enable_seqscan = off").update();
              return String.join(
                  "\n",
                  jdbc.sql(
                          "EXPLAIN "
                              + query.replaceFirst("\\?", "'txn_a'").replaceFirst("\\?", "1"))
                      .query(String.class)
                      .list());
            });
    assertThat(plan).contains("ix_invoice_lines_transaction_id");
  }

  @Test
  void deletingAnInvoiceKeepsItsTransactions() {
    saveInvoice("inv_1", "txn_a");

    invoices.deleteById("inv_1");

    assertThat(count("invoices") + count("invoice_lines") + count("invoice_line_tax_lines"))
        .isZero();
    assertThat(count("invoice_tax_rollups") + count("invoice_fee_rollups")).isZero();
    assertThat(count("transactions")).isEqualTo(1);
    assertThat(count("transaction_tax_lines")).isEqualTo(2);
  }

  @Test
  void aTransactionOnAnInvoiceCannotBeDeletedByTheDatabase() {
    saveInvoice("inv_1", "txn_a");

    assertThatThrownBy(() -> transactions.deleteById("txn_a"))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThat(count("transactions")).isEqualTo(1);
  }

  @Test
  void invoicePagesAndLocksAreBounded() {
    saveInvoice("inv_1", "txn_a");
    saveInvoice("inv_2", "txn_b");
    sql.clear();

    assertThat(invoices.findPage(0, 1).getContent())
        .extracting(InvoiceEntity::getId)
        .containsExactly("inv_2");
    assertThat(invoices.findPage(1, 1).hasNext()).isFalse();
    tx.executeWithoutResult(s -> invoices.findForUpdateById("inv_1"));

    assertThat(sql.statements().subList(0, 2))
        .allMatch(s -> s.contains("order by ie1_0.created_at desc,ie1_0.id desc"))
        .allMatch(s -> s.contains("fetch first ? rows only"));
    assertThat(sql.statements().get(2)).matches(".* for (no key )?update.*");
  }

  private void saveInvoice(String invoiceId, String... transactionIds) {
    tx.executeWithoutResult(
        s -> {
          var lines = new java.util.ArrayList<InvoiceLineEntity>();
          var grandTotal = BigDecimal.ZERO;
          for (int i = 0; i < transactionIds.length; i++) {
            TransactionEntity transaction =
                transactions.save(flight(transactionIds[i], "ext_" + transactionIds[i], "EUR"));
            lines.add(InvoiceLineEntity.snapshotOf(i, transaction));
            grandTotal = grandTotal.add(transaction.getTotal());
          }
          var invoice = new InvoiceEntity(invoiceId);
          invoice.replaceSnapshot(
              "EUR",
              grandTotal,
              lines,
              List.of(
                  new TaxLineEmbeddable("VAT", new BigDecimal("0.07"), new BigDecimal("30.80")),
                  new TaxLineEmbeddable("Airport tax", null, new BigDecimal("24.00"))),
              List.of(new FeeLineEmbeddable("YQ", new BigDecimal("50.00"))));
          invoices.save(invoice);
        });
  }

  private long count(String table) {
    return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
  }
}
