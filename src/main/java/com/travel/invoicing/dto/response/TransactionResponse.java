package com.travel.invoicing.dto.response;

import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import com.travel.invoicing.model.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Stored transaction with server id (brief L100, L122); metadata as stored (D12). */
public record TransactionResponse(
    String id,
    TransactionType type,
    String externalId,
    String currency,
    Instant occurredAt,
    BigDecimal total,
    List<TaxLine> taxLines,
    List<FeeLine> feeLines,
    JsonNode metadata,
    Instant createdAt,
    Instant updatedAt) {}
