package com.travel.invoicing.service;

public interface IdGenerator {

    String newTransactionId();

    String newInvoiceId();
}
