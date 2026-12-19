package com.travel.invoicing;

import static org.assertj.core.api.Assertions.assertThat;

import com.travel.invoicing.config.JacksonConfiguration;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Binds JSON with the application's real Boot-configured {@link JsonMapper} (application.yml +
 * {@link JacksonConfiguration}) and validates with Bean Validation, without a database.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    classes = AbstractJsonBindingTest.JacksonOnly.class)
public abstract class AbstractJsonBindingTest {

  @ImportAutoConfiguration(JacksonAutoConfiguration.class)
  @Import(JacksonConfiguration.class)
  static class JacksonOnly {}

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Autowired protected JsonMapper mapper;

  /** A fresh, mutable copy of one entry in {@code fixtures/task-b/seed-payloads.json}. */
  protected ObjectNode seed(String key) throws IOException {
    try (var stream = getClass().getResourceAsStream("/fixtures/task-b/seed-payloads.json")) {
      assertThat(stream).isNotNull();
      return (ObjectNode) mapper.readTree(stream).get(key).deepCopy();
    }
  }

  protected <T> T bind(JsonNode json, Class<T> type) {
    return mapper.treeToValue(json, type);
  }

  protected <T> T bind(String json, Class<T> type) {
    return mapper.readValue(json, type);
  }

  /** Property paths of every violation, e.g. {@code metadata.coupons[0].from}. */
  protected static Set<String> violations(Object value) {
    return VALIDATOR.validate(value).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }
}
