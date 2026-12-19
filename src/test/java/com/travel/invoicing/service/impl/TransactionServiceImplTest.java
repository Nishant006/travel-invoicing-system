package com.travel.invoicing.service.impl;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.exception.DuplicateTransactionException;
import com.travel.invoicing.mapper.TransactionMapper;
import com.travel.invoicing.repository.TransactionRepository;
import com.travel.invoicing.service.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransactionServiceImplTest {

    private static final String EXTERNAL_ID = "flight-TXL-LHR-2026-03-11";

    private final TransactionRepository repository = mock();
    private final TransactionMapper mapper = mock();
    private final IdGenerator idGenerator = mock();
    private final DuplicateTransactionResolver resolver = mock();
    private final PlatformTransactionManager transactionManager = mock();
    private final CreateTransactionRequest request = mock();
    private final DataIntegrityViolationException conflict = new DataIntegrityViolationException("duplicate key");

    private TransactionServiceImpl service;

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(request.externalId()).thenReturn(EXTERNAL_ID);
        when(idGenerator.newTransactionId()).thenReturn("txn_1", "txn_2");
        when(mapper.toNewEntity(any(), any())).thenReturn(mock(TransactionEntity.class));
        service = new TransactionServiceImpl(
                repository, mock(), mapper, idGenerator, resolver, mock(), transactionManager);
    }

    @Test
    void externalIdConflictReturnsTheExistingIdWithoutRetrying() {
        when(repository.saveAndFlush(any())).thenThrow(conflict);
        when(resolver.isExternalIdConflict(conflict)).thenReturn(true);
        when(resolver.findExistingId(EXTERNAL_ID)).thenReturn(Optional.of("txn_existing"));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOfSatisfying(
                        DuplicateTransactionException.class,
                        ex -> assertThat(ex.getExistingId()).isEqualTo("txn_existing"));
        verify(repository, times(1)).saveAndFlush(any());
    }

    @Test
    void conflictingRowDeletedBeforeLookupIsRetriedOnce() {
        TransactionEntity stored = mock(TransactionEntity.class);
        TransactionResponse response = mock(TransactionResponse.class);
        when(repository.saveAndFlush(any())).thenThrow(conflict).thenReturn(stored);
        when(resolver.isExternalIdConflict(conflict)).thenReturn(true);
        when(resolver.findExistingId(EXTERNAL_ID)).thenReturn(Optional.empty());
        when(mapper.toResponse(stored)).thenReturn(response);

        assertThat(service.create(request)).isSameAs(response);
        verify(repository, times(2)).saveAndFlush(any());
    }

    @Test
    void stillUnresolvedAfterTheRetryFails() {
        when(repository.saveAndFlush(any())).thenThrow(conflict);
        when(resolver.isExternalIdConflict(conflict)).thenReturn(true);
        when(resolver.findExistingId(EXTERNAL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request)).isSameAs(conflict);
        verify(repository, times(TransactionServiceImpl.MAX_CREATE_ATTEMPTS)).saveAndFlush(any());
    }

    @Test
    void otherIntegrityViolationsAreNotTreatedAsDuplicates() {
        when(repository.saveAndFlush(any())).thenThrow(conflict);
        when(resolver.isExternalIdConflict(conflict)).thenReturn(false);

        assertThatThrownBy(() -> service.create(request)).isSameAs(conflict);
        verify(resolver, never()).findExistingId(any());
        verify(repository, times(1)).saveAndFlush(any());
    }
}
