package com.travel.invoicing.exception;

public class TransactionAlreadyInvoicedException extends RuntimeException {

    public TransactionAlreadyInvoicedException(String transactionId) {
        super("Transaction " + transactionId + " is on an invoice and cannot be modified.");
    }
}
