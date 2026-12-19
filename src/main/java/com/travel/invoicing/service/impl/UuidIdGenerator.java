package com.travel.invoicing.service.impl;

import com.travel.invoicing.service.IdGenerator;
import org.springframework.stereotype.Component;

import java.util.UUID;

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
