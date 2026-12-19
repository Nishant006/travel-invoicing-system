package com.travel.invoicing.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record InvoiceResponse(
        String id,
        String currency,
        Instant createdAt,
        List<InvoiceLineResponse> lines,
        List<TaxLineResponse> taxRollup,
        List<FeeLineResponse> feeRollup,
        Map<String, BigDecimal> totals) {}
