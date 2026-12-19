package com.travel.invoicing.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import com.travel.invoicing.validation.ValidTaxRate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Government/VAT-style tax line (brief L83). {@code rate} is optional, omitted when absent (D25)
 * and held without trailing zeros, so a stored {@code 0.070000} is returned as {@code 0.07} (D24).
 */
public record TaxLine(
    @NotBlank String name,
    @JsonInclude(JsonInclude.Include.NON_NULL) @ValidTaxRate BigDecimal rate,
    @NotNull @ValidMoneyAmount BigDecimal amount) {

  public TaxLine {
    rate = rate == null ? null : rate.stripTrailingZeros();
  }
}
