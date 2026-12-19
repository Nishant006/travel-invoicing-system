package com.travel.invoicing.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * ISO-8601 date-time, with or without offset, kept as the received text so metadata round-trips
 * unchanged (OQ-10, D32). {@code null} is left to {@code @NotNull}/{@code @NotBlank}.
 */
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = IsoDateTimeValidator.class)
public @interface IsoDateTime {

  String message() default "must be an ISO-8601 date-time";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
