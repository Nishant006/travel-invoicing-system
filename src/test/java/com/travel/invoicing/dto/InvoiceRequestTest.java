package com.travel.invoicing.dto;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.CreateInvoiceRequest;
import com.travel.invoicing.dto.request.InvoiceTransactionSelection;
import com.travel.invoicing.dto.request.UpdateInvoiceRequest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceRequestTest extends AbstractJsonBindingTest {

    @ParameterizedTest
    @ValueSource(classes = {CreateInvoiceRequest.class, UpdateInvoiceRequest.class})
    void singleIdShapeIsValid(Class<? extends InvoiceTransactionSelection> type) {
        InvoiceTransactionSelection request = bind("{\"transaction_id\": \"txn_1\"}", type);

        assertThat(violations(request)).isEmpty();
        assertThat(request.ids()).containsExactly("txn_1");
    }

    @ParameterizedTest
    @ValueSource(classes = {CreateInvoiceRequest.class, UpdateInvoiceRequest.class})
    void listShapeIsValidAndKeepsRequestOrder(Class<? extends InvoiceTransactionSelection> type) {
        InvoiceTransactionSelection request = bind("{\"transaction_ids\": [\"txn_2\", \"txn_1\"]}", type);

        assertThat(violations(request)).isEmpty();
        assertThat(request.ids()).containsExactly("txn_2", "txn_1");
    }

    @ParameterizedTest
    @ValueSource(classes = {CreateInvoiceRequest.class, UpdateInvoiceRequest.class})
    void bothShapesOrNeitherAreInvalid(Class<? extends InvoiceTransactionSelection> type) {
        InvoiceTransactionSelection both =
                bind("{\"transaction_id\": \"txn_1\", \"transaction_ids\": [\"txn_2\"]}", type);
        InvoiceTransactionSelection neither = bind("{}", type);

        assertThat(violations(both)).containsExactly("exactlyOneShape");
        assertThat(violations(neither)).containsExactly("exactlyOneShape");
    }

    @ParameterizedTest
    @ValueSource(classes = {CreateInvoiceRequest.class, UpdateInvoiceRequest.class})
    void emptyListAndBlankIdsAreInvalid(Class<? extends InvoiceTransactionSelection> type) {
        assertThat(violations(bind("{\"transaction_ids\": []}", type))).containsExactly("transactionIds");
        assertThat(violations(bind("{\"transaction_ids\": [\"txn_1\", \" \"]}", type)))
                .containsExactly("transactionIds[1].<list element>");
        assertThat(violations(bind("{\"transaction_id\": \"  \"}", type))).containsExactly("transactionId");
    }
}
