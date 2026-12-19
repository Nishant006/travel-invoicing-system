package com.travel.invoicing.dto.response;

import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import com.travel.invoicing.model.TransactionType;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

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
        Instant createdAt) {}
