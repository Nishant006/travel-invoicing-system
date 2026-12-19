package com.travel.invoicing.dto;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.InvoiceRequest;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceRequestTest extends AbstractJsonBindingTest {

    @Test
    void singleIdShapeIsValid() {
        InvoiceRequest request = bind("{\"transaction_id\": \"txn_1\"}", InvoiceRequest.class);

        assertThat(violations(request)).isEmpty();
        assertThat(request.ids()).containsExactly("txn_1");
    }

    @Test
    void listShapeIsValidAndKeepsRequestOrder() {
        InvoiceRequest request = bind("{\"transaction_ids\": [\"txn_2\", \"txn_1\"]}", InvoiceRequest.class);

        assertThat(violations(request)).isEmpty();
        assertThat(request.ids()).containsExactly("txn_2", "txn_1");
    }

    @Test
    void bothShapesOrNeitherAreInvalid() {
        InvoiceRequest both =
                bind("{\"transaction_id\": \"txn_1\", \"transaction_ids\": [\"txn_2\"]}", InvoiceRequest.class);
        InvoiceRequest neither = bind("{}", InvoiceRequest.class);

        assertThat(violations(both)).containsExactly("exactlyOneShape");
        assertThat(violations(neither)).containsExactly("exactlyOneShape");
    }

    @Test
    void emptyListAndBlankIdsAreInvalid() {
        assertThat(violations(bind("{\"transaction_ids\": []}", InvoiceRequest.class)))
                .containsExactly("transactionIds");
        assertThat(violations(bind("{\"transaction_ids\": [\"txn_1\", \" \"]}", InvoiceRequest.class)))
                .containsExactly("transactionIds[1].<list element>");
        assertThat(violations(bind("{\"transaction_id\": \"  \"}", InvoiceRequest.class)))
                .containsExactly("transactionId");
    }

    @Test
    void listIsCappedAtOneThousandIds() {
        assertThat(violations(bind(idsBody(1000), InvoiceRequest.class))).isEmpty();
        assertThat(violations(bind(idsBody(1001), InvoiceRequest.class))).containsExactly("transactionIds");
    }

    private static String idsBody(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> "\"txn_" + i + "\"")
                .collect(Collectors.joining(",", "{\"transaction_ids\": [", "]}"));
    }
}
