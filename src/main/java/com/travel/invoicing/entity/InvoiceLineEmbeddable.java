package com.travel.invoicing.entity;

import com.travel.invoicing.model.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Embeddable
public record InvoiceLineEmbeddable(
        @Column(name = "transaction_id", nullable = false, length = 40)
        String transactionId,

        @Column(name = "type", nullable = false, length = 16)
        TransactionType type,

        @Column(name = "external_id", nullable = false) String externalId,

        @Column(name = "currency", nullable = false, length = 3)
        String currency,

        @Column(name = "occurred_at", nullable = false) Instant occurredAt,

        @Column(name = "total", nullable = false, precision = 19, scale = 2)
        BigDecimal total,

        @JdbcTypeCode(SqlTypes.JSON) @Column(name = "metadata", nullable = false)
        String metadata,

        @JdbcTypeCode(SqlTypes.JSON_ARRAY) @Column(name = "tax_lines", nullable = false)
        List<TaxLineEmbeddable> taxLines,

        @JdbcTypeCode(SqlTypes.JSON_ARRAY) @Column(name = "fee_lines", nullable = false)
        List<FeeLineEmbeddable> feeLines) {

    public static InvoiceLineEmbeddable snapshotOf(TransactionEntity transaction) {
        return new InvoiceLineEmbeddable(
                transaction.getId(),
                transaction.getType(),
                transaction.getExternalId(),
                transaction.getCurrency(),
                transaction.getOccurredAt(),
                transaction.getTotal(),
                transaction.getMetadata(),
                List.copyOf(transaction.getTaxLines()),
                List.copyOf(transaction.getFeeLines()));
    }
}
