package com.travel.invoicing.dto.response;

import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record InvoiceResponse(
        String id,
        String currency,
        Instant createdAt,
        List<InvoiceLineResponse> lines,
        List<TaxLine> taxRollup,
        List<FeeLine> feeRollup,
        Map<String, BigDecimal> totals) {}
