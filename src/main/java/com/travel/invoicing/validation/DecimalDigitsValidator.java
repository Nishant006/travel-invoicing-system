package com.travel.invoicing.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;

/** Validates {@link DecimalDigits}; {@code null} is left to {@code @NotNull}. */
public class DecimalDigitsValidator implements ConstraintValidator<DecimalDigits, BigDecimal> {

  private int maxInteger;
  private int maxFraction;

  @Override
  public void initialize(DecimalDigits shape) {
    this.maxInteger = shape.integer();
    this.maxFraction = shape.fraction();
  }

  @Override
  public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }
    BigDecimal normalized = value.stripTrailingZeros();
    int fraction = Math.max(normalized.scale(), 0);
    int integer = Math.max(normalized.precision() - normalized.scale(), 0);
    return fraction <= maxFraction && integer <= maxInteger;
  }
}
