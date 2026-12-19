package com.travel.invoicing.repository;

import com.travel.invoicing.entity.InvoiceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface InvoiceRepository
        extends JpaRepository<InvoiceEntity, String>, OffsetPagingRepository<InvoiceEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InvoiceEntity> findForUpdateById(String id);

    boolean existsByLinesTransactionId(String transactionId);
}
