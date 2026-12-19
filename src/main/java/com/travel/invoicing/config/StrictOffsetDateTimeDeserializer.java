package com.travel.invoicing.config;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/**
 * Reads an ISO-8601 date-time with offset from a JSON string only (L81, D29). Jackson's default
 * also accepts epoch numbers and expanded years that PostgreSQL cannot store; both fail here, so
 * they surface as 400 instead of being silently reinterpreted or failing in the database.
 */
public class StrictOffsetDateTimeDeserializer extends StdScalarDeserializer<OffsetDateTime> {

  static final int MIN_YEAR = 1;
  static final int MAX_YEAR = 9999;

  public StrictOffsetDateTimeDeserializer() {
    super(OffsetDateTime.class);
  }

  @Override
  public OffsetDateTime deserialize(JsonParser parser, DeserializationContext context) {
    if (!parser.hasToken(JsonToken.VALUE_STRING)) {
      return (OffsetDateTime) context.handleUnexpectedToken(OffsetDateTime.class, parser);
    }
    String text = parser.getString();
    try {
      OffsetDateTime value = OffsetDateTime.parse(text);
      if (value.getYear() < MIN_YEAR || value.getYear() > MAX_YEAR) {
        return (OffsetDateTime)
            context.handleWeirdStringValue(
                OffsetDateTime.class, text, "year must be between 0001 and 9999");
      }
      return value;
    } catch (DateTimeParseException e) {
      return (OffsetDateTime)
          context.handleWeirdStringValue(
              OffsetDateTime.class, text, "must be an ISO-8601 date-time with offset");
    }
  }
}
