package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RailMetadata(
        @NotNull List<@NotNull @Valid RailLeg> legs,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties)
        implements TransactionMetadata {

    public RailMetadata {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
