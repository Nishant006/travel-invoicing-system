package com.travel.invoicing.service.impl;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.exception.DuplicateTransactionException;
import com.travel.invoicing.exception.ResourceNotFoundException;
import com.travel.invoicing.mapper.TransactionMapper;
import com.travel.invoicing.repository.TransactionRepository;
import com.travel.invoicing.service.IdGenerator;
import com.travel.invoicing.service.TransactionService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

@Service
public class TransactionServiceImpl implements TransactionService {

    static final int MAX_CREATE_ATTEMPTS = 2;

    private final TransactionRepository repository;
    private final TransactionMapper mapper;
    private final IdGenerator idGenerator;
    private final DuplicateTransactionResolver duplicateResolver;
    private final TransactionTemplate writeTransaction;

    public TransactionServiceImpl(
            TransactionRepository repository,
            TransactionMapper mapper,
            IdGenerator idGenerator,
            DuplicateTransactionResolver duplicateResolver,
            PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.mapper = mapper;
        this.idGenerator = idGenerator;
        this.duplicateResolver = duplicateResolver;
        this.writeTransaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public TransactionResponse create(CreateTransactionRequest request) {
        for (int attempt = 1; ; attempt++) {
            try {
                return writeTransaction.execute(status -> insert(request));
            } catch (DataIntegrityViolationException ex) {
                if (!duplicateResolver.isExternalIdConflict(ex)) {
                    throw ex;
                }
                Optional<String> existingId = duplicateResolver.findExistingId(request.externalId());
                if (existingId.isPresent()) {
                    throw new DuplicateTransactionException(existingId.get());
                }
                if (attempt >= MAX_CREATE_ATTEMPTS) {
                    throw ex;
                }
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse get(String id) {
        return repository
                .findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));
    }

    private TransactionResponse insert(CreateTransactionRequest request) {
        TransactionEntity entity = mapper.toNewEntity(idGenerator.newTransactionId(), request);
        return mapper.toResponse(repository.saveAndFlush(entity));
    }
}
