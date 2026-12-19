package com.travel.invoicing.repository;

import com.travel.invoicing.IntegrationTest;
import com.travel.invoicing.SqlStatementRecorder;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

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
        TransactionEntity saved = repository.save(flight("ext_1", "EUR"));

        TransactionEntity stored = tx.execute(s -> loadFully(saved.getId()));

        assertThat(saved.getId()).matches("txn_[0-9a-f-]{36}");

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

        repository.save(flight("ext_1", "EUR"));

        assertThat(sql.statements()).noneMatch(s -> s.startsWith("select"));
        assertThat(sql.statements()).anyMatch(s -> s.startsWith("insert into transactions"));
    }

    @Test
    void lockQueriesTakeRowLocksAndLockManyRowsInIdOrder() {
        String first = repository.save(flight("ext_a", "EUR")).getId();
        String second = repository.save(flight("ext_b", "EUR")).getId();
        List<String> ascending = Stream.of(first, second).sorted().toList();
        sql.clear();

        List<TransactionEntity> locked = tx.execute(s -> {
            repository.findForUpdateById(first);
            return repository.findForUpdateByIdInOrderByIdAsc(ascending.reversed());
        });

        assertThat(locked).extracting(TransactionEntity::getId).containsExactlyElementsOf(ascending);
        assertThat(sql.statements())
                .filteredOn(s -> s.startsWith("select"))
                .hasSize(2)
                .allMatch(s -> s.matches(".* for (no key )?update.*"));
        assertThat(sql.statements().get(1)).contains("order by");
    }

    @Test
    void aLockedRowBlocksASecondWriter() throws Exception {
        String id = repository.save(flight("ext_1", "EUR")).getId();
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            repository.findForUpdateById(id);
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();

        try {
            assertThatThrownBy(() -> tx.executeWithoutResult(s -> {
                        jdbc.sql("SET LOCAL lock_timeout = '300ms'").update();
                        repository.findForUpdateById(id);
                    }))
                    .isInstanceOf(PessimisticLockingFailureException.class);
        } finally {
            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
        }
    }

    private TransactionEntity loadFully(String id) {
        TransactionEntity transaction = repository.findById(id).orElseThrow();
        transaction.getTaxLines().size();
        transaction.getFeeLines().size();
        return transaction;
    }
}
