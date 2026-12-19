package com.travel.invoicing.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.travel.invoicing.dto.request.metadata.TransactionMetadata;
import com.travel.invoicing.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionMetadataTest {

    @Test
    void jsonSubtypeNamesMatchTheTypeEnum() {
        Map<String, Class<?>> subtypes = Arrays.stream(TransactionMetadata.class
                        .getAnnotation(JsonSubTypes.class)
                        .value())
                .collect(Collectors.toMap(JsonSubTypes.Type::name, JsonSubTypes.Type::value));
        Map<String, Class<?>> byType = Arrays.stream(TransactionType.values())
                .collect(Collectors.toMap(TransactionType::value, TransactionMetadata::typeFor));

        assertThat(subtypes).isEqualTo(byType);
        assertThat(TransactionMetadata.class.getPermittedSubclasses())
                .containsExactlyInAnyOrderElementsOf(byType.values());
    }
}
