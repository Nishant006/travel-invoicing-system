package com.travel.invoicing.entity;

import com.travel.invoicing.model.TransactionType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Immutable
@Table(name = "invoice_lines")
public class InvoiceLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "invoice_lines_id")
    @SequenceGenerator(name = "invoice_lines_id", sequenceName = "invoice_lines_id_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private InvoiceEntity invoice;

    @Column(name = "transaction_id", nullable = false, length = 40)
    private String transactionId;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "type", nullable = false, length = 16)
    private TransactionType type;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "total", nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false)
    private String metadata;

    @ElementCollection
    @CollectionTable(name = "invoice_line_tax_lines", joinColumns = @JoinColumn(name = "invoice_line_id"))
    @OrderColumn(name = "position")
    private final List<TaxLineEmbeddable> taxLines = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "invoice_line_fee_lines", joinColumns = @JoinColumn(name = "invoice_line_id"))
    @OrderColumn(name = "position")
    private final List<FeeLineEmbeddable> feeLines = new ArrayList<>();

    protected InvoiceLineEntity() {}

    private InvoiceLineEntity(int position, TransactionEntity transaction) {
        this.position = position;
        this.transactionId = transaction.getId();
        this.type = transaction.getType();
        this.externalId = transaction.getExternalId();
        this.currency = transaction.getCurrency();
        this.occurredAt = transaction.getOccurredAt();
        this.total = transaction.getTotal();
        this.metadata = transaction.getMetadata();
        this.taxLines.addAll(transaction.getTaxLines());
        this.feeLines.addAll(transaction.getFeeLines());
    }

    public static InvoiceLineEntity snapshotOf(int position, TransactionEntity transaction) {
        return new InvoiceLineEntity(position, transaction);
    }

    void attachTo(InvoiceEntity owner) {
        this.invoice = owner;
    }

    public Long getId() {
        return id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public int getPosition() {
        return position;
    }

    public TransactionType getType() {
        return type;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getMetadata() {
        return metadata;
    }

    public List<TaxLineEmbeddable> getTaxLines() {
        return Collections.unmodifiableList(taxLines);
    }

    public List<FeeLineEmbeddable> getFeeLines() {
        return Collections.unmodifiableList(feeLines);
    }
}
