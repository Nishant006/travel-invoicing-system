package com.travel.invoicing.service.impl;

import com.travel.invoicing.service.IdGenerator;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** {@link IdGenerator} backed by random UUIDs: {@code txn_<uuid>} and {@code inv_<uuid>} (D10). */
@Component
public class UuidIdGenerator implements IdGenerator {

  private static final String TRANSACTION_PREFIX = "txn_";
  private static final String INVOICE_PREFIX = "inv_";

  @Override
  public String newTransactionId() {
    return TRANSACTION_PREFIX + UUID.randomUUID();
  }

  @Override
  public String newInvoiceId() {
    return INVOICE_PREFIX + UUID.randomUUID();
  }
}
