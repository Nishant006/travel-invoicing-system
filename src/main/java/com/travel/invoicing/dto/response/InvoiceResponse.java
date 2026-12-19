package com.travel.invoicing.dto.response;

import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Invoice header, snapshots, rollups and totals (brief L147, D17). {@code totals} holds {@code
 * grand_total} plus subtotals keyed by type, or by {@code fee_kind} for Navan fees.
 */
public record InvoiceResponse(
    String id,
    String currency,
    Instant createdAt,
    Instant updatedAt,
    List<InvoiceLineResponse> lines,
    List<TaxLine> taxRollup,
    List<FeeLine> feeRollup,
    Map<String, BigDecimal> totals) {}
