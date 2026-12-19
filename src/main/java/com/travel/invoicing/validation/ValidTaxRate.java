package com.travel.invoicing.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.PositiveOrZero;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Tax rate: {@code >= 0}, fits {@code NUMERIC(9,6)} by value (D05, D11, OQ-2). */
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@PositiveOrZero
@DecimalDigits(integer = 3, fraction = 6)
public @interface ValidTaxRate {

  String message() default "must be a non-negative rate with at most 6 decimal places";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
