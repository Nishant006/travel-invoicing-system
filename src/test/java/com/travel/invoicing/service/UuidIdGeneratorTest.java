package com.travel.invoicing.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.travel.invoicing.service.impl.UuidIdGenerator;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** T2.13 / D10: {@code txn_<uuid>} and {@code inv_<uuid>}. */
class UuidIdGeneratorTest {

  private final IdGenerator ids = new UuidIdGenerator();

  @Test
  void transactionIdsArePrefixedUuids() {
    var id = ids.newTransactionId();

    assertThat(id).startsWith("txn_");
    assertThat(UUID.fromString(id.substring(4)).toString()).isEqualTo(id.substring(4));
    assertThat(ids.newTransactionId()).isNotEqualTo(id);
  }

  @Test
  void invoiceIdsArePrefixedUuids() {
    var id = ids.newInvoiceId();

    assertThat(id).startsWith("inv_");
    assertThat(UUID.fromString(id.substring(4)).toString()).isEqualTo(id.substring(4));
  }
}
