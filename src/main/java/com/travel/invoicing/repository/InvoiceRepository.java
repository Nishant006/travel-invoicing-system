package com.travel.invoicing.repository;

import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEntity;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/** Invoice snapshot persistence (L66 seam) on Spring Data JPA (D34). */
public interface InvoiceRepository extends JpaRepository<InvoiceEntity, String> {

  /** Newest first, id as tie-breaker: a stable order for offset paging (D16). */
  Sort PAGE_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  /** Row lock for invoice PATCH / DELETE (L164-167, D18). */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<InvoiceEntity> findForUpdateById(String id);

  /**
   * One bounded page, newest first (L175-176, D16): SQL {@code OFFSET offset FETCH FIRST limit +
   * 1}; {@link Window#hasNext()} comes from that extra row, never from a COUNT.
   */
  default Window<InvoiceEntity> findPage(long offset, int limit) {
    return findBy(ScrollPositionUtils.skipping(offset), Limit.of(limit), PAGE_ORDER);
  }

  Window<InvoiceEntity> findBy(ScrollPosition position, Limit limit, Sort sort);

  /** "Is this transaction on an invoice?" (L157-158, L181), served by its index on lines. */
  boolean existsByLinesTransactionId(String transactionId);

  /**
   * Replaces an invoice's frozen snapshot (L164). Hibernate flushes inserts before orphan deletes,
   * so a line for a transaction that stays on the invoice would violate {@code
   * uq_invoice_lines_invoice_transaction}; the old lines are therefore flushed away first.
   */
  default InvoiceEntity rebuildSnapshot(
      InvoiceEntity invoice,
      String currency,
      BigDecimal grandTotal,
      List<InvoiceLineEntity> lines,
      List<TaxLineEmbeddable> taxRollup,
      List<FeeLineEmbeddable> feeRollup) {
    invoice.clearLines();
    flush();
    invoice.replaceSnapshot(currency, grandTotal, lines, taxRollup, feeRollup);
    return invoice;
  }
}
