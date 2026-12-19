package com.travel.invoicing.exception;

import tools.jackson.databind.DatabindException;

public class InvalidMetadataException extends RuntimeException {

    public InvalidMetadataException(DatabindException cause) {
        super(cause.getOriginalMessage(), cause);
    }

    @Override
    public synchronized DatabindException getCause() {
        return (DatabindException) super.getCause();
    }
}
