package com.travel.invoicing.repository;

import com.travel.invoicing.entity.TransactionEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/** Transaction persistence (L66 seam) on Spring Data JPA (D34). */
public interface TransactionRepository extends JpaRepository<TransactionEntity, String> {

  /** Newest first, id as tie-breaker: a stable order for offset paging (D16). */
  Sort PAGE_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  /** Row lock for PATCH / DELETE (L157-158, L167, D18). */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<TransactionEntity> findForUpdateById(String id);

  /** Locks every referenced row in ascending id order so invoice writers cannot deadlock (D18). */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  List<TransactionEntity> findForUpdateByIdInOrderByIdAsc(Collection<String> ids);

  /**
   * One bounded page, newest first (L175-176, D16): SQL {@code OFFSET offset FETCH FIRST limit +
   * 1}; {@link Window#hasNext()} comes from that extra row, never from a COUNT.
   */
  default Window<TransactionEntity> findPage(long offset, int limit) {
    return findBy(ScrollPositionUtils.skipping(offset), Limit.of(limit), PAGE_ORDER);
  }

  Window<TransactionEntity> findBy(ScrollPosition position, Limit limit, Sort sort);
}
