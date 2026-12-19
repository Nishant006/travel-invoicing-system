package com.travel.invoicing.service.impl;

import com.travel.invoicing.repository.TransactionRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class DuplicateTransactionResolver {

    static final String EXTERNAL_ID_CONSTRAINT = "uq_transactions_external_id";

    private final TransactionRepository repository;

    public DuplicateTransactionResolver(TransactionRepository repository) {
        this.repository = repository;
    }

    public boolean isExternalIdConflict(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                return EXTERNAL_ID_CONSTRAINT.equals(violation.getConstraintName());
            }
        }
        return false;
    }

    @Transactional(readOnly = true)
    public Optional<String> findExistingId(String externalId) {
        return repository.findIdByExternalId(externalId);
    }
}
