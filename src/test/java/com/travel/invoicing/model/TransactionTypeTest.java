package com.travel.invoicing.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionTypeTest {

    @Test
    void briefTypeAndFeeKindValuesAreExact() {
        assertThat(Arrays.stream(TransactionType.values()).map(TransactionType::value))
                .containsExactly("flight", "hotel", "rail", "navan_fee");
        assertThat(Arrays.stream(FeeKind.values()).map(FeeKind::value)).containsExactly("trip_fee", "agent_call_fee");
    }
}
