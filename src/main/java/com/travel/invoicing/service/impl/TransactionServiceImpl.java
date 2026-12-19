package com.travel.invoicing.service.impl;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.request.UpdateTransactionRequest;
import com.travel.invoicing.dto.request.metadata.TransactionMetadata;
import com.travel.invoicing.dto.response.PageResponse;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.dto.response.TransactionSummaryResponse;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.exception.DuplicateTransactionException;
import com.travel.invoicing.exception.ResourceNotFoundException;
import com.travel.invoicing.exception.TransactionAlreadyInvoicedException;
import com.travel.invoicing.mapper.TransactionMapper;
import com.travel.invoicing.repository.InvoiceRepository;
import com.travel.invoicing.repository.TransactionRepository;
import com.travel.invoicing.service.TransactionService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Window;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.MapBindingResult;
import org.springframework.validation.Validator;

import java.util.HashMap;
import java.util.Optional;

@Service
public class TransactionServiceImpl implements TransactionService {

    static final int MAX_CREATE_ATTEMPTS = 2;
    static final String EXTERNAL_ID_CONSTRAINT = "uq_transactions_external_id";

    private static final String REQUEST_NAME = "updateTransactionRequest";
    private static final String METADATA_PATH = "metadata";

    private final TransactionRepository repository;
    private final InvoiceRepository invoiceRepository;
    private final TransactionMapper mapper;
    private final Validator validator;
    private final TransactionTemplate writeTransaction;

    public TransactionServiceImpl(
            TransactionRepository repository,
            InvoiceRepository invoiceRepository,
            TransactionMapper mapper,
            Validator validator,
            PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.invoiceRepository = invoiceRepository;
        this.mapper = mapper;
        this.validator = validator;
        this.writeTransaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public TransactionResponse create(CreateTransactionRequest request) {
        for (int attempt = 1; ; attempt++) {
            try {
                return writeTransaction.execute(status -> insert(request));
            } catch (DataIntegrityViolationException ex) {
                if (!isExternalIdConflict(ex)) {
                    throw ex;
                }
                Optional<String> existingId = repository.findIdByExternalId(request.externalId());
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

    @Override
    @Transactional(rollbackFor = BindException.class)
    public TransactionResponse update(String id, UpdateTransactionRequest request) throws BindException {
        TransactionEntity entity = lockUninvoiced(id);
        TransactionMetadata metadata =
                request.metadata() == null ? null : validated(mapper.toMetadata(entity.getType(), request.metadata()));
        mapper.applyUpdate(entity, request, metadata);
        return mapper.toResponse(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void delete(String id) {
        repository.delete(lockUninvoiced(id));
        repository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionSummaryResponse> list(int limit, int offset) {
        Window<TransactionEntity> page = repository.findPage(offset, limit);
        return new PageResponse<>(
                page.getContent().stream().map(mapper::toSummary).toList(), limit, offset, page.hasNext());
    }

    private static boolean isExternalIdConflict(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                return EXTERNAL_ID_CONSTRAINT.equals(violation.getConstraintName());
            }
        }
        return false;
    }

    private TransactionEntity lockUninvoiced(String id) {
        TransactionEntity entity =
                repository.findForUpdateById(id).orElseThrow(() -> new ResourceNotFoundException("Transaction", id));
        if (invoiceRepository.existsByLinesTransactionId(id)) {
            throw new TransactionAlreadyInvoicedException(id);
        }
        return entity;
    }

    private TransactionMetadata validated(TransactionMetadata metadata) throws BindException {
        BindingResult errors = new MapBindingResult(new HashMap<>(), REQUEST_NAME);
        errors.pushNestedPath(METADATA_PATH);
        validator.validate(metadata, errors);
        errors.popNestedPath();
        if (errors.hasErrors()) {
            throw new BindException(errors);
        }
        return metadata;
    }

    private TransactionResponse insert(CreateTransactionRequest request) {
        TransactionEntity entity = mapper.toNewEntity(request);
        return mapper.toResponse(repository.saveAndFlush(entity));
    }
}
