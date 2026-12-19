package com.travel.invoicing.exception;

public class InvoiceTotalOutOfRangeException extends RuntimeException {

    public InvoiceTotalOutOfRangeException() {
        super("Invoice total exceeds supported range.");
    }
}
