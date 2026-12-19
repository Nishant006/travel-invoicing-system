package com.travel.invoicing.exception;

public class DuplicateTransactionException extends RuntimeException {

    private final String existingId;

    public DuplicateTransactionException(String existingId) {
        super("A transaction with this external_id already exists");
        this.existingId = existingId;
    }

    public String getExistingId() {
        return existingId;
    }
}
