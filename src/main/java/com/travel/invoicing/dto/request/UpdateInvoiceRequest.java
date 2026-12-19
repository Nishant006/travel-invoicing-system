package com.travel.invoicing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** {@code PATCH /invoices/{id}} body: same shape as create (brief L164). */
public record UpdateInvoiceRequest(
    @Pattern(regexp = ".*\\S.*", message = "must not be blank") String transactionId,
    @Size(min = 1) List<@NotBlank String> transactionIds)
    implements InvoiceTransactionSelection {}
