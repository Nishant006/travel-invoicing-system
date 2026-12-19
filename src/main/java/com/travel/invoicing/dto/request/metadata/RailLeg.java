package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.travel.invoicing.validation.IsoDateTime;
import jakarta.validation.constraints.NotBlank;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RailLeg(
        @NotBlank String origin,
        @NotBlank String destination,
        @NotBlank @IsoDateTime String departure,
        @NotBlank @IsoDateTime String arrival,
        String trainNumber,
        @JsonProperty("class") String travelClass,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

    public RailLeg {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
