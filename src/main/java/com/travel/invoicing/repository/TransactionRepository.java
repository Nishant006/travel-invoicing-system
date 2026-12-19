package com.travel.invoicing.repository;

import com.travel.invoicing.entity.TransactionEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository
        extends JpaRepository<TransactionEntity, String>, OffsetPagingRepository<TransactionEntity, String> {

    @Query("select t.id from TransactionEntity t where t.externalId = :externalId")
    Optional<String> findIdByExternalId(String externalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TransactionEntity> findForUpdateById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<TransactionEntity> findForUpdateByIdInOrderByIdAsc(Collection<String> ids);
}
