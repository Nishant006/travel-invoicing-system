package com.travel.invoicing.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

public record TaxLineResponse(
        String name,
        @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal rate,
        BigDecimal amount) {

    public TaxLineResponse {
        rate = rate == null ? null : rate.stripTrailingZeros();
    }
}
