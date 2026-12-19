package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.model.FeeKind;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NavanFeeMetadata(
        @NotNull FeeKind feeKind,
        String description,
        String relatedExternalId,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties)
        implements TransactionMetadata {

    public NavanFeeMetadata {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
