package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.IsoDateTime;
import jakarta.validation.constraints.NotBlank;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlightCoupon(
        @NotBlank String flightNumber,
        String carrier,
        @NotBlank String from,
        @NotBlank String to,
        @NotBlank @IsoDateTime String departure,
        @NotBlank @IsoDateTime String arrival,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

    public FlightCoupon {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
