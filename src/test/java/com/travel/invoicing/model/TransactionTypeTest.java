package com.travel.invoicing.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.travel.invoicing.model.metadata.TransactionMetadata;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionTypeTest {

    @Test
    void jsonSubtypeNamesMatchTheTypeEnum() {
        Map<String, Class<?>> subtypes = Arrays.stream(TransactionMetadata.class
                        .getAnnotation(JsonSubTypes.class)
                        .value())
                .collect(Collectors.toMap(JsonSubTypes.Type::name, JsonSubTypes.Type::value));
        Map<String, Class<?>> byType = Arrays.stream(TransactionType.values())
                .collect(Collectors.toMap(TransactionType::value, TransactionType::metadataType));

        assertThat(subtypes).isEqualTo(byType);
        assertThat(TransactionMetadata.class.getPermittedSubclasses())
                .containsExactlyInAnyOrderElementsOf(byType.values());
    }

    @Test
    void briefTypeAndFeeKindValuesAreExact() {
        assertThat(Arrays.stream(TransactionType.values()).map(TransactionType::value))
                .containsExactly("flight", "hotel", "rail", "navan_fee");
        assertThat(Arrays.stream(FeeKind.values()).map(FeeKind::value)).containsExactly("trip_fee", "agent_call_fee");
    }
}
