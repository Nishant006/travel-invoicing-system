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

/**
 * Invoice header with its frozen snapshot lines and stored tax / fee rollups (L141-147, D03, D15).
 * Deleting an invoice removes the snapshot only, never the transactions (L165).
 */
@Entity
@Table(name = "invoices")
public class InvoiceEntity extends AbstractTimestampedEntity {

  @Column(name = "currency", nullable = false, length = 3)
  private String currency;

  @Column(name = "grand_total", nullable = false, precision = 19, scale = 2)
  private BigDecimal grandTotal;

  @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("position")
  private List<InvoiceLineEntity> lines = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "invoice_tax_rollups", joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  private List<TaxLineEmbeddable> taxRollup = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "invoice_fee_rollups", joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  private List<FeeLineEmbeddable> feeRollup = new ArrayList<>();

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

  /**
   * Removes every snapshot line so the orphan deletes can be flushed before replacement lines are
   * inserted (see {@code InvoiceRepository#rebuildSnapshot}).
   */
  public void clearLines() {
    lines.clear();
  }

  /** Replaces the whole snapshot (create and PATCH rebuild it from current transactions, L164). */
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
