package com.travel.invoicing.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limits a decimal's integer digits and decimal places, measured by value so {@code 21.700} counts
 * as two places (OQ-2). Unlike {@code @Digits}, which counts the raw scale, values are never
 * rejected for trailing zeros and never rounded (D05).
 */
@Documented
@Target({
  ElementType.FIELD,
  ElementType.PARAMETER,
  ElementType.ANNOTATION_TYPE,
  ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DecimalDigitsValidator.class)
public @interface DecimalDigits {

  String message() default
      "must have at most {integer} integer digits and {fraction} decimal places";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  int integer();

  int fraction();
}
