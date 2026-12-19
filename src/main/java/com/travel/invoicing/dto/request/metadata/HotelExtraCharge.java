package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelExtraCharge(
        String name,
        @ValidMoneyAmount BigDecimal amount,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

    public HotelExtraCharge {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
