package com.travel.invoicing.dto.request;

import com.travel.invoicing.validation.ValidMoneyAmount;
import com.travel.invoicing.validation.ValidTaxRate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TaxLineRequest(
        @NotBlank String name,
        @ValidTaxRate BigDecimal rate,
        @NotNull @ValidMoneyAmount BigDecimal amount) {}
