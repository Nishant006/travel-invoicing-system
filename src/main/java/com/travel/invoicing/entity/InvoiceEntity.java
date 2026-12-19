package com.travel.invoicing.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "invoices")
public class InvoiceEntity extends AbstractTimestampedEntity {

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "grand_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal grandTotal;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private final List<InvoiceLineEntity> lines = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "invoice_tax_rollups", joinColumns = @JoinColumn(name = "invoice_id"))
    @OrderColumn(name = "position")
    private final List<TaxLineEmbeddable> taxRollup = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "invoice_fee_rollups", joinColumns = @JoinColumn(name = "invoice_id"))
    @OrderColumn(name = "position")
    private final List<FeeLineEmbeddable> feeRollup = new ArrayList<>();

    protected InvoiceEntity() {}

    public InvoiceEntity(String id) {
        super(id);
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public List<InvoiceLineEntity> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public List<TaxLineEmbeddable> getTaxRollup() {
        return Collections.unmodifiableList(taxRollup);
    }

    public List<FeeLineEmbeddable> getFeeRollup() {
        return Collections.unmodifiableList(feeRollup);
    }

    public void clearLines() {
        lines.clear();
    }

    public void replaceSnapshot(
            String currency,
            BigDecimal grandTotal,
            List<InvoiceLineEntity> snapshotLines,
            List<TaxLineEmbeddable> taxRollup,
            List<FeeLineEmbeddable> feeRollup) {
        this.currency = currency;
        this.grandTotal = grandTotal;
        lines.clear();
        snapshotLines.forEach(line -> line.attachTo(this));
        lines.addAll(snapshotLines);
        this.taxRollup.clear();
        this.taxRollup.addAll(taxRollup);
        this.feeRollup.clear();
        this.feeRollup.addAll(feeRollup);
    }
}
