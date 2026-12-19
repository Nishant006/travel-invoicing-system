package com.travel.invoicing.exception;

import java.util.Collection;

public class CurrencyMismatchException extends RuntimeException {

    public CurrencyMismatchException(Collection<String> currencies) {
        super("Transactions on one invoice must share a currency; found " + String.join(", ", currencies) + ".");
    }
}
