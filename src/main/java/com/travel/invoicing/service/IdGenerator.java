package com.travel.invoicing.service;

/** The single source of server-generated resource ids (D10). */
public interface IdGenerator {

  /** A new transaction id, {@code txn_<uuid>}. */
  String newTransactionId();

  /** A new invoice id, {@code inv_<uuid>}. */
  String newInvoiceId();
}
