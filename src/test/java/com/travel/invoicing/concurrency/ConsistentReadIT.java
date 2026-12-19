package com.travel.invoicing.concurrency;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.mapper.TransactionMapper;
import com.travel.invoicing.service.InvoiceCalculator;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;

class ConsistentReadIT extends AbstractApiIT {

    private static final List<String> TRIP_KEYS = List.of("flight", "hotel", "rail", "trip_fee", "agent_call_fee");

    private final AtomicReference<Runnable> interleavedWrite = new AtomicReference<>();

    @MockitoSpyBean
    private InvoiceCalculator calculator;

    @MockitoSpyBean
    private TransactionMapper transactionMapper;

    private Answer<Object> commitInterleavedWriteFirst() {
        return invocation -> {
            Runnable write = interleavedWrite.getAndSet(null);
            if (write != null) {
                write.run();
            }
            return invocation.callRealMethod();
        };
    }

    @Test
    void invoiceGetReturnsOneVersionWhenAPatchCommitsBetweenHeaderAndLines() throws Exception {
        List<String> ids = new ArrayList<>();
        for (String key : TRIP_KEYS) {
            ids.add(create(seed(key)));
        }
        String invoiceId = body(postJson("/invoices", Map.of("transaction_ids", ids)))
                .get("id")
                .asString();
        doAnswer(commitInterleavedWriteFirst()).when(calculator).taxRollup(anyList());
        interleavedWrite.set(() -> patchJson("/invoices/" + invoiceId, Map.of("transaction_ids", ids.subList(0, 4)))
                .expectStatus()
                .isOk());

        JsonNode invoice = body(get("/invoices/" + invoiceId));

        assertThat(interleavedWrite.get()).isNull();
        assertThat(invoice.get("lines").size()).isEqualTo(5);
        assertThat(invoice.at("/totals/grand_total").decimalValue()).isEqualByComparingTo("685.70");
        assertThat(body(get("/invoices/" + invoiceId)).get("lines").size()).isEqualTo(4);
    }

    @Test
    void transactionGetReturnsOneVersionWhenAPatchCommitsBetweenHeaderAndLines() throws Exception {
        String flight = create(seed("flight"));
        doAnswer(commitInterleavedWriteFirst()).when(transactionMapper).toResponse(any(TransactionEntity.class));
        interleavedWrite.set(() -> patchJson("/transactions/" + flight, "{\"total\": 300, \"tax_lines\": []}")
                .expectStatus()
                .isOk());

        JsonNode transaction = body(get("/transactions/" + flight));

        assertThat(interleavedWrite.get()).isNull();
        assertThat(transaction.get("total").decimalValue()).isEqualByComparingTo("220.00");
        assertThat(transaction.get("tax_lines").size()).isEqualTo(1);
        assertThat(body(get("/transactions/" + flight)).get("tax_lines").size()).isZero();
    }
}
