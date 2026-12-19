package com.travel.invoicing.dto;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.UpdateTransactionRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateTransactionRequestTest extends AbstractJsonBindingTest {

    @Test
    void emptyBodyIsInvalid() {
        UpdateTransactionRequest request = bind("{}", UpdateTransactionRequest.class);

        assertThat(violations(request)).containsExactly("anyUpdatableFieldPresent");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"total\": 230.00}",
                "{\"occurred_at\": \"2026-03-12T08:00:00+01:00\"}",
                "{\"tax_lines\": []}",
                "{\"fee_lines\": [{\"name\": \"YQ\", \"amount\": 25.00}]}",
                "{\"metadata\": {\"origin\": \"LHR\"}}"
            })
    void anyOneUpdatableFieldIsEnough(String body) {
        assertThat(violations(bind(body, UpdateTransactionRequest.class))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"total\": 1, \"type\": \"hotel\"}|type",
                "{\"total\": 1, \"external_id\": \"x\"}|externalId",
                "{\"total\": 1, \"currency\": null}|currency"
            })
    void identityFieldsCannotBeSentEvenAsNull(String bodyAndPath) {
        String[] parts = bodyAndPath.split("\\|");

        assertThat(violations(bind(parts[0], UpdateTransactionRequest.class))).containsExactly(parts[1]);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"metadata\": null}", "{\"metadata\": 5}", "{\"metadata\": []}"})
    void metadataWhenSentMustBeAnObject(String body) {
        assertThat(violations(bind(body, UpdateTransactionRequest.class))).contains("metadataAnObjectWhenPresent");
    }

    @Test
    void metadataDecimalsKeepScaleAndPrecision() {
        UpdateTransactionRequest request = bind(
                "{\"metadata\": {\"fare\": 220.00, \"precise\": 12345678901234567890.123}}",
                UpdateTransactionRequest.class);

        assertThat(mapper.writeValueAsString(request.metadata()))
                .isEqualTo("{\"fare\":220.00,\"precise\":12345678901234567890.123}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"occurred_at\": 0}", "{\"occurred_at\": \"+10000-01-01T00:00:00Z\"}"})
    void occurredAtFollowsTheSameStrictRulesAsCreate(String body) {
        assertThatThrownBy(() -> bind(body, UpdateTransactionRequest.class)).isInstanceOf(JacksonException.class);
    }

    @Test
    void changedMoneyAndLinesAreValidatedLikeCreate() {
        UpdateTransactionRequest request = bind(
                "{\"total\": 21.705, \"tax_lines\": [{\"name\": \" \", \"amount\": -1}]}",
                UpdateTransactionRequest.class);

        assertThat(violations(request)).containsExactlyInAnyOrder("total", "taxLines[0].name", "taxLines[0].amount");
    }
}
