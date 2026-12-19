package com.travel.invoicing.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record InvoiceSummaryResponse(String id, String currency, BigDecimal grandTotal, Instant createdAt) {}
