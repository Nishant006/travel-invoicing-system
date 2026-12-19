package com.travel.invoicing.service;

import com.travel.invoicing.service.impl.UuidIdGenerator;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UuidIdGeneratorTest {

    private final IdGenerator ids = new UuidIdGenerator();

    @Test
    void transactionIdsArePrefixedUuids() {
        String id = ids.newTransactionId();

        assertThat(id).startsWith("txn_");
        assertThat(UUID.fromString(id.substring(4)).toString()).isEqualTo(id.substring(4));
        assertThat(ids.newTransactionId()).isNotEqualTo(id);
    }

    @Test
    void invoiceIdsArePrefixedUuids() {
        String id = ids.newInvoiceId();

        assertThat(id).startsWith("inv_");
        assertThat(UUID.fromString(id.substring(4)).toString()).isEqualTo(id.substring(4));
    }
}
