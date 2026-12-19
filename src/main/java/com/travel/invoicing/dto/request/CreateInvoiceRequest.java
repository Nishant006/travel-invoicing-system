package com.travel.invoicing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** {@code POST /invoices} body (brief L122-137). */
public record CreateInvoiceRequest(
    @Pattern(regexp = ".*\\S.*", message = "must not be blank") String transactionId,
    @Size(min = 1) List<@NotBlank String> transactionIds)
    implements InvoiceTransactionSelection {}
