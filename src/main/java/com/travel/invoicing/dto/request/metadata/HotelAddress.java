package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelAddress(
        @NotBlank String street,
        @NotBlank String city,
        @NotBlank String country,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

    public HotelAddress {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
