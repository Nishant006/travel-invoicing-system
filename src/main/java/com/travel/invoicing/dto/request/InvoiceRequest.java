package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InvoiceRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank")
        String transactionId,

        @Size(min = 1, max = 1000) List<@NotBlank String> transactionIds) {

    @JsonIgnore
    @AssertTrue(message = "exactly one of transaction_id or transaction_ids is required")
    public boolean isExactlyOneShape() {
        return (transactionId == null) != (transactionIds == null);
    }

    public List<String> ids() {
        return transactionId != null ? List.of(transactionId) : List.copyOf(transactionIds);
    }
}
