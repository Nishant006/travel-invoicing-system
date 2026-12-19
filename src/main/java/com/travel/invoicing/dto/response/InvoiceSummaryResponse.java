package com.travel.invoicing.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

/** List item for {@code GET /invoices} (brief L176, D16). */
public record InvoiceSummaryResponse(
    String id, String currency, BigDecimal grandTotal, Instant createdAt, Instant updatedAt) {}
