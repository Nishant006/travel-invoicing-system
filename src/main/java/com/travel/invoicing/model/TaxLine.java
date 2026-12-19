package com.travel.invoicing.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import com.travel.invoicing.validation.ValidTaxRate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TaxLine(
        @NotBlank String name,

        @JsonInclude(JsonInclude.Include.NON_NULL) @ValidTaxRate
        BigDecimal rate,

        @NotNull @ValidMoneyAmount BigDecimal amount) {

    public TaxLine {
        rate = rate == null ? null : rate.stripTrailingZeros();
    }
}
