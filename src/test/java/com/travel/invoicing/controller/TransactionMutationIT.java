package com.travel.invoicing.controller;

import com.travel.invoicing.AbstractApiIT;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEntity;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.repository.InvoiceRepository;
import com.travel.invoicing.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionMutationIT extends AbstractApiIT {

    private static final String MISSING_ID = "txn_00000000-0000-0000-0000-000000000000";

    @Autowired
    TransactionRepository transactions;

    @Autowired
    InvoiceRepository invoices;

    @Autowired
    TransactionTemplate tx;

    @Test
    void patchPersistsChangedFieldsAndReplacesListsWholesale() throws Exception {
        String id = create(seed("flight"));
        JsonNode before = body(get("/transactions/" + id));
        String patch = """
                {"total": 230.5, "occurred_at": "2026-04-01T10:00:00+02:00",
                 "tax_lines": [{"name": "Airport tax", "amount": 13}],
                 "fee_lines": []}""";

        RestTestClient.ResponseSpec response = patchJson("/transactions/" + id, patch);

        response.expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON);
        JsonNode updated = body(response);
        assertThat(body(get("/transactions/" + id))).isEqualTo(updated);
        assertThat(updated.get("total").decimalValue()).isEqualTo(new BigDecimal("230.50"));
        assertThat(updated.get("occurred_at").asString()).isEqualTo("2026-04-01T08:00:00Z");
        assertThat(updated.get("tax_lines"))
                .isEqualTo(mapper.readTree("[{\"name\":\"Airport tax\",\"amount\":13.00}]"));
        assertThat(updated.get("fee_lines").isEmpty()).isTrue();
        for (String unchanged : List.of("id", "type", "external_id", "currency", "metadata", "created_at")) {
            assertThat(updated.get(unchanged)).as(unchanged).isEqualTo(before.get(unchanged));
        }
        assertThat(count("transaction_tax_lines")).isEqualTo(1);
        assertThat(count("transaction_fee_lines")).isZero();
    }

    @Test
    void patchReplacesMetadataWholesaleAndKeepsExtraFields() throws Exception {
        String id = create(seed("flight"));
        ObjectNode metadata = (ObjectNode) seed("flight").get("metadata");
        metadata.put("destination", "CDG").put("loyalty_tier", "gold");

        JsonNode updated =
                body(patchJson("/transactions/" + id, mapper.createObjectNode().set("metadata", metadata))
                        .expectStatus()
                        .isOk());

        assertThat(updated.get("metadata")).isEqualTo(metadata);
        assertThat(body(get("/transactions/" + id)).get("metadata")).isEqualTo(metadata);
    }

    @Test
    void patchMetadataIsValidatedAgainstTheStoredType() throws Exception {
        String id = create(seed("hotel"));
        JsonNode before = body(get("/transactions/" + id));
        ObjectNode metadata = (ObjectNode) seed("hotel").get("metadata");
        metadata.put("name", " ").put("check_out", metadata.get("check_in").asString());

        JsonNode problem = assertPatchRejected(id, mapper.createObjectNode().set("metadata", metadata));

        assertThat(problem.get("detail").asString()).isEqualTo("Invalid request content.");
        assertThat(errors(problem))
                .containsExactly(
                        "metadata.checkOutAfterCheckIn: check_out must be after check_in",
                        "metadata.name: must not be blank");
        assertThat(body(get("/transactions/" + id))).isEqualTo(before);
    }

    @Test
    void patchCannotStoreHotelMetadataOnAFlight() throws Exception {
        String id = create(seed("flight"));

        JsonNode problem = assertPatchRejected(
                id, mapper.createObjectNode().set("metadata", seed("hotel").get("metadata")));

        assertThat(errors(problem))
                .contains("metadata.origin: must not be blank", "metadata.coupons: must not be null");
    }

    @Test
    void patchUnknownFeeKindIsRejectedWithTheAcceptedValues() throws Exception {
        String id = create(seed("trip_fee"));

        JsonNode problem = assertPatchRejected(id, "{\"metadata\": {\"fee_kind\": \"lounge_fee\"}}");

        assertThat(problem.get("detail").asString())
                .isEqualTo("Invalid value for 'metadata.fee_kind': must be one of trip_fee, agent_call_fee.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"total", "occurred_at", "tax_lines", "fee_lines"})
    void patchExplicitNullIsRejected(String field) throws Exception {
        String id = create(seed("flight"));

        JsonNode problem = assertPatchRejected(id, "{\"" + field + "\": null}");

        assertThat(problem.get("detail").asString()).isEqualTo("Invalid value for '" + field + "'.");
    }

    @Test
    void patchIdentityFieldsAndEmptyBodyAreRejected() throws Exception {
        String id = create(seed("flight"));

        assertThat(errors(assertPatchRejected(
                        id, "{\"total\": 1, \"type\": \"hotel\", \"external_id\": \"x\", \"currency\": \"USD\"}")))
                .containsExactly(
                        "currency: cannot be changed", "externalId: cannot be changed", "type: cannot be changed");
        assertThat(errors(assertPatchRejected(id, "{}")))
                .containsExactly(
                        "anyUpdatableFieldPresent: at least one of total, tax_lines, fee_lines, metadata, occurred_at");
    }

    @Test
    void patchWithUnstorableTextRollsBack() throws Exception {
        String id = create(seed("flight"));
        JsonNode before = body(get("/transactions/" + id));

        JsonNode problem =
                assertPatchRejected(id, "{\"total\": 1, \"tax_lines\": [{\"name\": \"VAT\\u0000\", \"amount\": 1}]}");

        assertThat(problem.get("detail").asString())
                .isEqualTo("Request contains a NUL character, which cannot be stored.");
        assertThat(body(get("/transactions/" + id))).isEqualTo(before);
    }

    @Test
    void patchAndDeleteOfMissingTransactionReturn404() {
        RestTestClient.ResponseSpec patch = patchJson("/transactions/" + MISSING_ID, "{\"total\": 1}");
        patch.expectStatus().isNotFound().expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(body(patch).get("detail").asString()).isEqualTo("Transaction " + MISSING_ID + " not found");

        delete("/transactions/" + MISSING_ID)
                .expectStatus()
                .isNotFound()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void deleteRemovesAnUninvoicedTransactionAndItsLines() throws Exception {
        String id = create(seed("flight"));
        String other = create(seed("trip_fee"));

        delete("/transactions/" + id).expectStatus().isNoContent().expectBody().isEmpty();

        get("/transactions/" + id).expectStatus().isNotFound();
        get("/transactions/" + other).expectStatus().isOk();
        assertThat(count("transactions")).isEqualTo(1);
        assertThat(count("transaction_tax_lines")).isZero();
        assertThat(count("transaction_fee_lines")).isZero();
    }

    @Test
    void patchOfAnInvoicedTransactionReturns409AndPersistsNothing() throws Exception {
        String id = create(seed("flight"));
        invoice(id);
        JsonNode before = body(get("/transactions/" + id));

        RestTestClient.ResponseSpec response =
                patchJson("/transactions/" + id, "{\"total\": 1, \"tax_lines\": [], \"fee_lines\": []}");

        response.expectStatus().isEqualTo(409).expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(body(response).get("detail").asString())
                .isEqualTo("Transaction " + id + " is on an invoice and cannot be modified.");
        assertThat(body(get("/transactions/" + id))).isEqualTo(before);
    }

    @Test
    void deleteOfAnInvoicedTransactionReturns409AndDeletesNothing() throws Exception {
        String id = create(seed("flight"));
        invoice(id);

        delete("/transactions/" + id)
                .expectStatus()
                .isEqualTo(409)
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);

        get("/transactions/" + id).expectStatus().isOk();
        assertThat(count("transaction_tax_lines")).isEqualTo(1);
        assertThat(count("transaction_fee_lines")).isEqualTo(1);
    }

    @Test
    void patchErrorsFollowBodyThenNotFoundThenInvoicedThenStoredTypePrecedence() throws Exception {
        String id = create(seed("flight"));
        invoice(id);
        String storedTypeMismatch = "{\"metadata\": {\"name\": \"Hotel\", \"check_in\": \"2026-04-01\","
                + " \"check_out\": \"2026-04-02\"}}";

        assertPatchRejected(MISSING_ID, "{\"type\": \"hotel\"}");
        assertPatchRejected(id, "{\"type\": \"hotel\"}");
        patchJson("/transactions/" + MISSING_ID, storedTypeMismatch)
                .expectStatus()
                .isNotFound();
        patchJson("/transactions/" + id, storedTypeMismatch).expectStatus().isEqualTo(409);
    }

    private JsonNode assertPatchRejected(String id, Object body) {
        RestTestClient.ResponseSpec response = patchJson("/transactions/" + id, body);
        response.expectStatus().isBadRequest().expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
        return body(response);
    }

    private void invoice(String transactionId) {
        tx.executeWithoutResult(status -> {
            TransactionEntity transaction = transactions.findById(transactionId).orElseThrow();
            InvoiceEntity invoice = new InvoiceEntity("inv_seeded");
            invoice.replaceSnapshot(
                    transaction.getCurrency(),
                    transaction.getTotal(),
                    List.of(InvoiceLineEntity.snapshotOf(0, transaction)),
                    List.of(),
                    List.of());
            invoices.save(invoice);
        });
    }
}
