package com.travel.invoicing.repository;

import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.util.ScrollPositionUtils;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<TransactionEntity, String> {

    Sort PAGE_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    @Query("select t.id from TransactionEntity t where t.externalId = :externalId")
    Optional<String> findIdByExternalId(String externalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TransactionEntity> findForUpdateById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<TransactionEntity> findForUpdateByIdInOrderByIdAsc(Collection<String> ids);

    default Window<TransactionEntity> findPage(long offset, int limit) {
        return findBy(ScrollPositionUtils.skipping(offset), Limit.of(limit), PAGE_ORDER);
    }

    Window<TransactionEntity> findBy(ScrollPosition position, Limit limit, Sort sort);
}
