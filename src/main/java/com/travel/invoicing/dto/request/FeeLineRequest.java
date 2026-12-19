package com.travel.invoicing.dto.request;

import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record FeeLineRequest(
        @NotBlank String name, @NotNull @ValidMoneyAmount BigDecimal amount) {}
