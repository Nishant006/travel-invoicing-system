package com.travel.invoicing.model;

import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Carrier/merchant fee on one transaction, kept apart from taxes (brief L84). */
public record FeeLine(@NotBlank String name, @NotNull @ValidMoneyAmount BigDecimal amount) {}
