package com.travel.invoicing.concurrency;

import com.travel.invoicing.AbstractApiIT;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrentDuplicateCreateIT extends AbstractApiIT {

    private static final int CONCURRENT_REQUESTS = 10;

    @RepeatedTest(5)
    void concurrentCreatesWithOneExternalIdStoreOneRow() throws Exception {
        String body = mapper.writeValueAsString(seed("flight"));
        CyclicBarrier barrier = new CyclicBarrier(CONCURRENT_REQUESTS);
        List<Outcome> outcomes = new ArrayList<>();

        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)) {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
                Callable<Outcome> post = () -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    EntityExchangeResult<String> result =
                            postJson("/transactions", body).returnResult(String.class);
                    return new Outcome(result.getStatus().value(), mapper.readTree(result.getResponseBody()));
                };
                futures.add(executor.submit(post));
            }
            for (Future<Outcome> future : futures) {
                outcomes.add(future.get(30, TimeUnit.SECONDS));
            }
        }

        List<Outcome> created =
                outcomes.stream().filter(outcome -> outcome.status() == 201).toList();
        assertThat(created).hasSize(1);
        String winnerId = created.getFirst().body().get("id").asString();
        assertThat(outcomes)
                .filteredOn(outcome -> outcome.status() != 201)
                .hasSize(CONCURRENT_REQUESTS - 1)
                .allSatisfy(outcome -> {
                    assertThat(outcome.status()).isEqualTo(409);
                    assertThat(outcome.body().get("existing_id").asString()).isEqualTo(winnerId);
                });
        assertThat(count("transactions")).isEqualTo(1);
        assertThat(count("transaction_tax_lines")).isEqualTo(1);
        assertThat(count("transaction_fee_lines")).isEqualTo(1);
    }

    private record Outcome(int status, JsonNode body) {}
}
