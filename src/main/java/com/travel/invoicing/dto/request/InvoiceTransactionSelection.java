package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;

import java.util.List;

public interface InvoiceTransactionSelection {

    String transactionId();

    List<String> transactionIds();

    @JsonIgnore
    @AssertTrue(message = "exactly one of transaction_id or transaction_ids is required")
    default boolean isExactlyOneShape() {
        return (transactionId() == null) != (transactionIds() == null);
    }

    default List<String> ids() {
        return transactionId() != null ? List.of(transactionId()) : List.copyOf(transactionIds());
    }
}
