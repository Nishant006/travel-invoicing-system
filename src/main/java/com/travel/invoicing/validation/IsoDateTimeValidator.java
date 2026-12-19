package com.travel.invoicing.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.function.Function;

/** Validates {@link IsoDateTime}: an ISO-8601 offset or local date-time (D32). */
public class IsoDateTimeValidator implements ConstraintValidator<IsoDateTime, String> {

  private static final List<Function<String, TemporalAccessor>> PARSERS =
      List.of(OffsetDateTime::parse, LocalDateTime::parse);

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    return value == null || PARSERS.stream().anyMatch(parser -> parses(parser, value));
  }

  private static boolean parses(Function<String, TemporalAccessor> parser, String value) {
    try {
      parser.apply(value);
      return true;
    } catch (DateTimeParseException e) {
      return false;
    }
  }
}
