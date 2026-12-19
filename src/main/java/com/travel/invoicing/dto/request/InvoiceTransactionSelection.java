package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import java.util.List;

/**
 * The transactions an invoice covers: exactly one of {@code transaction_id} or a non-empty {@code
 * transaction_ids} (brief L128-137, D04). Shared by create and update, which use the same body
 * shape (L164).
 */
public interface InvoiceTransactionSelection {

  String transactionId();

  List<String> transactionIds();

  @JsonIgnore
  @AssertTrue(message = "exactly one of transaction_id or transaction_ids is required")
  default boolean isExactlyOneShape() {
    return (transactionId() == null) != (transactionIds() == null);
  }

  /** Requested ids in request order, whichever shape was used. */
  default List<String> ids() {
    return transactionId() != null ? List.of(transactionId()) : List.copyOf(transactionIds());
  }
}
