package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlightMetadata(
        @NotBlank String origin,
        @NotBlank String destination,
        @NotNull @ValidMoneyAmount BigDecimal fare,
        @NotNull List<@NotNull @Valid FlightCoupon> coupons,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties)
        implements TransactionMetadata {

    public FlightMetadata {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }
}
