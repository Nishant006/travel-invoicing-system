package com.travel.invoicing.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class InvoiceEntity extends AbstractTimestampedEntity {

    private static final String ID_PREFIX = "inv_";

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "grand_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal grandTotal;

    @ElementCollection
    @OnDelete(action = OnDeleteAction.CASCADE)
    @CollectionTable(name = "invoice_lines", joinColumns = @JoinColumn(name = "invoice_id"))
    @OrderColumn(name = "position")
    private List<InvoiceLineEmbeddable> lines = new ArrayList<>();

    protected InvoiceEntity() {}

    public InvoiceEntity(String currency, BigDecimal grandTotal, List<InvoiceLineEmbeddable> lines) {
        super(ID_PREFIX + UUID.randomUUID());
        replaceSnapshot(currency, grandTotal, lines);
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public List<InvoiceLineEmbeddable> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public void replaceSnapshot(String currency, BigDecimal grandTotal, List<InvoiceLineEmbeddable> lines) {
        this.currency = currency;
        this.grandTotal = grandTotal;
        this.lines = new ArrayList<>(lines);
    }
}
