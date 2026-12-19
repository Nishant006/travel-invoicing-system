package com.travel.invoicing.concurrency;

import com.travel.invoicing.AbstractApiIT;
import org.junit.jupiter.api.RepeatedTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrentTransactionMutationIT extends AbstractApiIT {

    private static final int CONCURRENT_REQUESTS = 8;

    @RepeatedTest(5)
    void overlappingPatchesNeverTearTheLineLists() throws Exception {
        String id = create(seed("flight"));
        List<ObjectNode> patches = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
            patches.add(patch(i));
        }
        CyclicBarrier barrier = new CyclicBarrier(CONCURRENT_REQUESTS);

        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (ObjectNode patch : patches) {
                Callable<Integer> request = () -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return patchJson("/transactions/" + id, patch)
                            .returnResult(String.class)
                            .getStatus()
                            .value();
                };
                futures.add(executor.submit(request));
            }
            for (Future<Integer> future : futures) {
                assertThat(future.get(30, TimeUnit.SECONDS)).isEqualTo(200);
            }
        }

        JsonNode stored = body(get("/transactions/" + id));
        ObjectNode winner = patches.stream()
                .filter(patch -> patch.get("total")
                                .decimalValue()
                                .compareTo(stored.get("total").decimalValue())
                        == 0)
                .findFirst()
                .orElseThrow();
        assertThat(stored.get("tax_lines")).isEqualTo(winner.get("tax_lines"));
        assertThat(stored.get("fee_lines")).isEqualTo(winner.get("fee_lines"));
        assertThat(count("transaction_tax_lines"))
                .isEqualTo(winner.get("tax_lines").size());
        assertThat(count("transaction_fee_lines"))
                .isEqualTo(winner.get("fee_lines").size());
    }

    @RepeatedTest(5)
    void overlappingPatchAndDeleteLeaveNoOrphanedLines() throws Exception {
        String id = create(seed("flight"));
        ObjectNode patch = patch(CONCURRENT_REQUESTS - 1);
        CyclicBarrier barrier = new CyclicBarrier(2);

        int patchStatus;
        int deleteStatus;
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Integer> patched = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return patchJson("/transactions/" + id, patch)
                        .returnResult(String.class)
                        .getStatus()
                        .value();
            });
            Future<Integer> deleted = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return delete("/transactions/" + id)
                        .returnResult(String.class)
                        .getStatus()
                        .value();
            });
            patchStatus = patched.get(30, TimeUnit.SECONDS);
            deleteStatus = deleted.get(30, TimeUnit.SECONDS);
        }

        assertThat(deleteStatus).isEqualTo(204);
        assertThat(patchStatus).isIn(200, 404);
        get("/transactions/" + id).expectStatus().isNotFound();
        assertThat(count("transactions")).isZero();
        assertThat(count("transaction_tax_lines")).isZero();
        assertThat(count("transaction_fee_lines")).isZero();
    }

    private static BigDecimal money(int amount) {
        return BigDecimal.valueOf(amount, 0).setScale(2);
    }

    private ObjectNode patch(int writer) {
        ObjectNode patch = mapper.createObjectNode().put("total", 100 + writer);
        ArrayNode taxLines = patch.putArray("tax_lines");
        for (int line = 0; line <= writer; line++) {
            taxLines.addObject().put("name", "tax-" + writer + "-" + line).put("amount", money(writer + line));
        }
        ArrayNode feeLines = patch.putArray("fee_lines");
        for (int line = 0; line < CONCURRENT_REQUESTS - writer; line++) {
            feeLines.addObject().put("name", "fee-" + writer + "-" + line).put("amount", money(line));
        }
        return patch;
    }
}
