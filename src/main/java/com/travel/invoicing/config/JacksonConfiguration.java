package com.travel.invoicing.config;

import java.time.OffsetDateTime;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

/**
 * Strict JSON types (D11): no silent string/number/boolean coercion, no truncating {@code 2.5} into
 * an integer, no enum chosen by its ordinal (L96), and offset date-times only from ISO-8601 strings
 * with a four-digit year (L81, D29). Untyped decimals (unknown or PATCH metadata) bind as {@code
 * BigDecimal}, so {@code 220.00} and long values return unchanged (D12). Snake-case naming comes
 * from {@code spring.jackson.property-naming-strategy} (D23); unknown top-level properties stay
 * ignored by Boot's default (D08).
 */
@Configuration(proxyBeanMethods = false)
public class JacksonConfiguration {

  @Bean
  JsonMapperBuilderCustomizer strictJsonTypes() {
    return builder ->
        builder
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .configure(StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN, true)
            .withCoercionConfig(
                LogicalType.Textual,
                config ->
                    config
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
            .withCoercionConfig(
                LogicalType.Enum,
                config -> config.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail))
            .addModule(
                new SimpleModule("strict-date-times")
                    .addDeserializer(OffsetDateTime.class, new StrictOffsetDateTimeDeserializer()));
  }
}
