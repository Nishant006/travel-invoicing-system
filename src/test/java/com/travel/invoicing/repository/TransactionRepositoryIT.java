package com.travel.invoicing.repository;

import com.travel.invoicing.IntegrationTest;
import com.travel.invoicing.SqlStatementRecorder;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Window;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.travel.invoicing.repository.PersistenceTestData.flight;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class TransactionRepositoryIT {

    @Autowired
    TransactionRepository repository;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    SqlStatementRecorder sql;

    private static List<String> ids(Window<TransactionEntity> window) {
        return window.getContent().stream().map(TransactionEntity::getId).toList();
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @BeforeEach
    void emptyTables() {
        jdbc.sql("TRUNCATE invoices, transactions CASCADE").update();
    }

    @Test
    void storesAndReadsEveryColumnLineAndMetadataExactly() {
        TransactionEntity saved = repository.save(flight("txn_1", "ext_1", "EUR"));

        TransactionEntity stored = tx.execute(s -> loadFully("txn_1"));

        assertThat(stored.getExternalId()).isEqualTo("ext_1");
        assertThat(stored.getTotal()).isEqualTo(new BigDecimal("220.00"));
        assertThat(stored.getTaxLines()).extracting(TaxLineEmbeddable::name).containsExactly("VAT", "Airport tax");
        assertThat(stored.getTaxLines().get(0).rate()).isEqualByComparingTo("0.07");
        assertThat(stored.getTaxLines().get(1).rate()).isNull();
        assertThat(stored.getFeeLines())
                .singleElement()
                .satisfies(f -> assertThat(f.name()).isEqualTo("YQ"));
        assertThat(jsonMapper.readTree(stored.getMetadata()))
                .isEqualTo(jsonMapper.readTree(PersistenceTestData.FLIGHT_METADATA));
        assertThat(stored.getMetadata()).contains("220.00").contains("12345678901234567890.123");
        assertThat(saved.getCreatedAt()).isNotNull().isEqualTo(stored.getCreatedAt());
    }

    @Test
    void newTransactionIsInsertedWithoutAPrecedingSelect() {
        sql.clear();

        repository.save(flight("txn_1", "ext_1", "EUR"));

        assertThat(sql.statements()).noneMatch(s -> s.startsWith("select"));
        assertThat(sql.statements()).anyMatch(s -> s.startsWith("insert into transactions"));
    }

    @Test
    void duplicateExternalIdViolatesTheNamedUniqueConstraint() {
        repository.save(flight("txn_1", "ext_dup", "EUR"));

        assertThatThrownBy(() -> repository.save(flight("txn_2", "ext_dup", "EUR")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .rootCause()
                .isNotNull();
        assertThatThrownBy(() -> repository.saveAndFlush(flight("txn_3", "ext_dup", "EUR")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .cause()
                .isInstanceOfSatisfying(
                        ConstraintViolationException.class,
                        e -> assertThat(e.getConstraintName()).isEqualTo("uq_transactions_external_id"));
        assertThat(count("transactions")).isEqualTo(1);
    }

    @Test
    void replacingLinesLeavesExactlyTheNewOrderedRows() {
        repository.save(flight("txn_1", "ext_1", "EUR"));

        tx.executeWithoutResult(s -> repository
                .findForUpdateById("txn_1")
                .orElseThrow()
                .replaceTaxLines(List.of(new TaxLineEmbeddable("City tax", null, new BigDecimal("3.00")))));

        assertThat(jdbc.sql("SELECT position || ':' || name FROM transaction_tax_lines ORDER BY position")
                        .query(String.class)
                        .list())
                .containsExactly("0:City tax");
    }

    @Test
    void lockQueriesTakeRowLocksAndLockManyRowsInIdOrder() {
        repository.save(flight("txn_b", "ext_b", "EUR"));
        repository.save(flight("txn_a", "ext_a", "EUR"));
        sql.clear();

        List<TransactionEntity> locked = tx.execute(s -> {
            repository.findForUpdateById("txn_a");
            return repository.findForUpdateByIdInOrderByIdAsc(List.of("txn_b", "txn_a"));
        });

        assertThat(locked).extracting(TransactionEntity::getId).containsExactly("txn_a", "txn_b");
        assertThat(sql.statements())
                .filteredOn(s -> s.startsWith("select"))
                .hasSize(2)
                .allMatch(s -> s.matches(".* for (no key )?update.*"));
        assertThat(sql.statements().get(1)).contains("order by");
    }

    @Test
    void aLockedRowBlocksASecondWriter() throws Exception {
        repository.save(flight("txn_1", "ext_1", "EUR"));
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            repository.findForUpdateById("txn_1");
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();

        try {
            assertThatThrownBy(() -> tx.executeWithoutResult(s -> {
                        jdbc.sql("SET LOCAL lock_timeout = '300ms'").update();
                        repository.findForUpdateById("txn_1");
                    }))
                    .isInstanceOf(PessimisticLockingFailureException.class);
        } finally {
            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void pagesAreBoundedNewestFirstAndKnowTheLastPageWithoutCounting() {
        for (int i = 0; i < 5; i++) {
            repository.save(flight("txn_" + i, "ext_" + i, "EUR"));
        }
        sql.clear();

        assertThat(ids(repository.findPage(0, 2))).containsExactly("txn_4", "txn_3");
        assertThat(repository.findPage(0, 2).hasNext()).isTrue();
        assertThat(ids(repository.findPage(2, 2))).containsExactly("txn_2", "txn_1");
        assertThat(ids(repository.findPage(3, 2))).containsExactly("txn_1", "txn_0");
        assertThat(repository.findPage(3, 2).hasNext()).isFalse();
        assertThat(ids(repository.findPage(4, 2))).containsExactly("txn_0");
        assertThat(ids(repository.findPage(5, 2))).isEmpty();

        assertThat(sql.statements())
                .allMatch(s -> s.contains("order by te1_0.created_at desc,te1_0.id desc"))
                .allMatch(s -> s.contains("fetch first ? rows only"))
                .noneMatch(s -> s.contains("count("));
    }

    private TransactionEntity loadFully(String id) {
        TransactionEntity transaction = repository.findById(id).orElseThrow();
        transaction.getTaxLines().size();
        transaction.getFeeLines().size();
        return transaction;
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
