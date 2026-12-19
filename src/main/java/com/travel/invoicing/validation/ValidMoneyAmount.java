package com.travel.invoicing.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.PositiveOrZero;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Money amount: {@code >= 0}, fits {@code NUMERIC(19,2)} by value (L118, D05, D11, OQ-2). */
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@PositiveOrZero
@DecimalDigits(integer = 17, fraction = 2)
public @interface ValidMoneyAmount {

  String message() default "must be a non-negative amount with at most 2 decimal places";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
