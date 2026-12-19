package com.travel.invoicing.exception;

public class DuplicateInvoiceTransactionException extends RuntimeException {

    public DuplicateInvoiceTransactionException(String transactionId) {
        super("Transaction " + transactionId + " is listed more than once.");
    }
}
