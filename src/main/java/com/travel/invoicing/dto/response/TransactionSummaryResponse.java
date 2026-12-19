package com.travel.invoicing.dto.response;

import com.travel.invoicing.model.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionSummaryResponse(
        String id,
        TransactionType type,
        String externalId,
        String currency,
        Instant occurredAt,
        BigDecimal total,
        Instant createdAt) {}
