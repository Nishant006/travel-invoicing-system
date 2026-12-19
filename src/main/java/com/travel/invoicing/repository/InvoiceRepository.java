package com.travel.invoicing.repository;

import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEntity;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.util.ScrollPositionUtils;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, String> {

    Sort PAGE_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InvoiceEntity> findForUpdateById(String id);

    default Window<InvoiceEntity> findPage(long offset, int limit) {
        return findBy(ScrollPositionUtils.skipping(offset), Limit.of(limit), PAGE_ORDER);
    }

    Window<InvoiceEntity> findBy(ScrollPosition position, Limit limit, Sort sort);

    boolean existsByLinesTransactionId(String transactionId);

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
