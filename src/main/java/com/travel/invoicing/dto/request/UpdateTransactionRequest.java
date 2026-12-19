package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;

public record UpdateTransactionRequest(
        OffsetDateTime occurredAt,
        @ValidMoneyAmount BigDecimal total,
        List<@NotNull @Valid TaxLine> taxLines,
        List<@NotNull @Valid FeeLine> feeLines,
        JsonNode metadata,
        @Null(message = "cannot be changed") JsonNode type,
        @Null(message = "cannot be changed") JsonNode externalId,
        @Null(message = "cannot be changed") JsonNode currency) {

    @JsonIgnore
    @AssertTrue(message = "at least one of total, tax_lines, fee_lines, metadata, occurred_at")
    public boolean isAnyUpdatableFieldPresent() {
        return Stream.of(occurredAt, total, taxLines, feeLines, metadata).anyMatch(f -> f != null);
    }

    @JsonIgnore
    @AssertTrue(message = "metadata must be a JSON object")
    public boolean isMetadataAnObjectWhenPresent() {
        return metadata == null || metadata.isObject();
    }
}
