package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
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

public final class UpdateTransactionRequest {

    @JsonSetter(nulls = Nulls.FAIL)
    private OffsetDateTime occurredAt;

    @JsonSetter(nulls = Nulls.FAIL)
    @ValidMoneyAmount
    private BigDecimal total;

    @JsonSetter(nulls = Nulls.FAIL)
    private List<@NotNull @Valid TaxLine> taxLines;

    @JsonSetter(nulls = Nulls.FAIL)
    private List<@NotNull @Valid FeeLine> feeLines;

    @JsonProperty
    private JsonNode metadata;

    @JsonProperty
    @Null(message = "cannot be changed")
    private JsonNode type;

    @JsonProperty
    @Null(message = "cannot be changed")
    private JsonNode externalId;

    @JsonProperty
    @Null(message = "cannot be changed")
    private JsonNode currency;

    private UpdateTransactionRequest() {}

    public OffsetDateTime occurredAt() {
        return occurredAt;
    }

    public BigDecimal total() {
        return total;
    }

    public List<TaxLine> taxLines() {
        return taxLines;
    }

    public List<FeeLine> feeLines() {
        return feeLines;
    }

    public JsonNode metadata() {
        return metadata;
    }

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
