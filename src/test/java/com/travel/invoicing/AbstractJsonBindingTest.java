package com.travel.invoicing;

import com.travel.invoicing.config.JacksonConfiguration;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        classes = AbstractJsonBindingTest.JacksonOnly.class)
public abstract class AbstractJsonBindingTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Autowired
    protected JsonMapper mapper;

    protected static Set<String> violations(Object value) {
        return VALIDATOR.validate(value).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    protected ObjectNode seed(String key) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/task-b/seed-payloads.json")) {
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

    @ImportAutoConfiguration(JacksonAutoConfiguration.class)
    @Import(JacksonConfiguration.class)
    static class JacksonOnly {}
}
