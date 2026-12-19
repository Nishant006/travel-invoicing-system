package com.travel.invoicing.concurrency;

import com.travel.invoicing.AbstractApiIT;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrentInvoiceMutationIT extends AbstractApiIT {

    private static final List<String> TRIP_KEYS = List.of("flight", "hotel", "rail", "trip_fee", "agent_call_fee");

    private static int status(RestTestClient.ResponseSpec response) {
        return response.returnResult(String.class).getStatus().value();
    }

    private static List<Integer> concurrently(List<Supplier<RestTestClient.ResponseSpec>> requests) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(requests.size());
        try (ExecutorService executor = Executors.newFixedThreadPool(requests.size())) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (Supplier<RestTestClient.ResponseSpec> request : requests) {
                Callable<Integer> task = () -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return status(request.get());
                };
                futures.add(executor.submit(task));
            }
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        }
    }

    private static List<String> lineIds(JsonNode invoice) {
        return invoice.get("lines")
                .valueStream()
                .map(line -> line.get("transaction_id").asString())
                .toList();
    }

    private RestTestClient.ResponseSpec createInvoice(String transactionId) {
        return postJson("/invoices", Map.of("transaction_id", transactionId));
    }

    private List<String> createTrip() throws Exception {
        List<String> ids = new ArrayList<>();
        for (String key : TRIP_KEYS) {
            ids.add(create(seed(key)));
        }
        return ids;
    }

    @RepeatedTest(5)
    void invoiceCreateAndTransactionPatchNeverLeaveABilledTransactionChanged() throws Exception {
        String flight = create(seed("flight"));

        List<Integer> statuses = concurrently(
                List.of(() -> createInvoice(flight), () -> patchJson("/transactions/" + flight, "{\"total\": 300}")));

        assertThat(statuses.get(0)).isEqualTo(201);
        assertThat(statuses.get(1)).isIn(200, 409);
        BigDecimal stored = body(get("/transactions/" + flight)).get("total").decimalValue();
        BigDecimal billed = jdbc.sql("SELECT total FROM invoice_lines WHERE transaction_id = ?")
                .param(flight)
                .query(BigDecimal.class)
                .single();
        assertThat(billed).isEqualByComparingTo(stored);
        assertThat(stored).isEqualByComparingTo(statuses.get(1) == 200 ? "300.00" : "220.00");
    }

    @RepeatedTest(5)
    void invoiceCreateAndTransactionDeleteNeverBillADeletedTransaction() throws Exception {
        String flight = create(seed("flight"));

        List<Integer> statuses =
                concurrently(List.of(() -> createInvoice(flight), () -> delete("/transactions/" + flight)));

        if (statuses.get(1) == 204) {
            assertThat(statuses.get(0)).isEqualTo(404);
            assertThat(count("transactions")).isZero();
            assertThat(count("invoices")).isZero();
        } else {
            assertThat(statuses).containsExactly(201, 409);
            get("/transactions/" + flight).expectStatus().isOk();
            assertThat(count("invoice_lines")).isEqualTo(1);
        }
    }

    @RepeatedTest(5)
    void overlappingInvoicePatchesNeverTearTheSnapshot() throws Exception {
        List<String> trip = createTrip();
        String invoiceId = body(createInvoice(trip.getFirst()).expectStatus().isCreated())
                .get("id")
                .asString();
        List<List<String>> selections = new ArrayList<>();
        for (int size = 1; size <= trip.size(); size++) {
            selections.add(trip.subList(trip.size() - size, trip.size()));
        }

        List<Integer> statuses = concurrently(selections.stream()
                .<Supplier<RestTestClient.ResponseSpec>>map(
                        selection -> () -> patchJson("/invoices/" + invoiceId, Map.of("transaction_ids", selection)))
                .toList());

        assertThat(statuses).containsOnly(200);
        JsonNode invoice = body(get("/invoices/" + invoiceId));
        assertThat(selections).contains(lineIds(invoice));
        assertThat(count("invoice_lines")).isEqualTo(lineIds(invoice).size());
        BigDecimal lineSum = invoice.get("lines")
                .valueStream()
                .map(line -> line.get("total").decimalValue())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(invoice.get("totals").get("grand_total").decimalValue()).isEqualByComparingTo(lineSum);
    }

    @RepeatedTest(5)
    void overlappingInvoicePatchAndDeleteLeaveNoOrphanedLines() throws Exception {
        List<String> trip = createTrip();
        String invoiceId = body(createInvoice(trip.getFirst()).expectStatus().isCreated())
                .get("id")
                .asString();

        List<Integer> statuses = concurrently(List.of(
                () -> patchJson("/invoices/" + invoiceId, Map.of("transaction_ids", trip)),
                () -> delete("/invoices/" + invoiceId)));

        assertThat(statuses.get(0)).isIn(200, 404);
        assertThat(statuses.get(1)).isEqualTo(204);
        get("/invoices/" + invoiceId).expectStatus().isNotFound();
        assertThat(count("invoices")).isZero();
        assertThat(count("invoice_lines")).isZero();
        assertThat(count("transactions")).isEqualTo(trip.size());
    }
}
