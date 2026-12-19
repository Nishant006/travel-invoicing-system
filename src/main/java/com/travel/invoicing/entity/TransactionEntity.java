package com.travel.invoicing.entity;

import com.travel.invoicing.model.TransactionType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A stored travel transaction (L76-94): identity and money are columns, tax and fee lines are their
 * own tables, type-specific fields are JSONB (L98, D14). {@code external_id}, {@code type} and
 * {@code currency} never change after create (D13).
 */
@Entity
@Table(name = "transactions")
public class TransactionEntity extends AbstractTimestampedEntity {

  @Column(name = "external_id", nullable = false, updatable = false)
  private String externalId;

  @Column(name = "type", nullable = false, updatable = false, length = 16)
  private TransactionType type;

  @Column(name = "currency", nullable = false, updatable = false, length = 3)
  private String currency;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "total", nullable = false, precision = 19, scale = 2)
  private BigDecimal total;

  /** Raw JSON object text; converted only by Spring's {@code JsonMapper} (D34). */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "metadata", nullable = false)
  private String metadata;

  @ElementCollection
  @CollectionTable(
      name = "transaction_tax_lines",
      joinColumns = @JoinColumn(name = "transaction_id"))
  @OrderColumn(name = "position")
  private List<TaxLineEmbeddable> taxLines = new ArrayList<>();

  @ElementCollection
  @CollectionTable(
      name = "transaction_fee_lines",
      joinColumns = @JoinColumn(name = "transaction_id"))
  @OrderColumn(name = "position")
  private List<FeeLineEmbeddable> feeLines = new ArrayList<>();

  protected TransactionEntity() {}

  public TransactionEntity(String id, String externalId, TransactionType type, String currency) {
    super(id);
    this.externalId = externalId;
    this.type = type;
    this.currency = currency;
  }

  public String getExternalId() {
    return externalId;
  }

  public TransactionType getType() {
    return type;
  }

  public String getCurrency() {
    return currency;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public void setOccurredAt(Instant occurredAt) {
    this.occurredAt = occurredAt;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }

  public String getMetadata() {
    return metadata;
  }

  public void setMetadata(String metadata) {
    this.metadata = metadata;
  }

  public List<TaxLineEmbeddable> getTaxLines() {
    return Collections.unmodifiableList(taxLines);
  }

  /** Replaces every tax line in order (lists are replaced wholesale, D13). */
  public void replaceTaxLines(List<TaxLineEmbeddable> lines) {
    taxLines.clear();
    taxLines.addAll(lines);
  }

  public List<FeeLineEmbeddable> getFeeLines() {
    return Collections.unmodifiableList(feeLines);
  }

  /** Replaces every fee line in order (lists are replaced wholesale, D13). */
  public void replaceFeeLines(List<FeeLineEmbeddable> lines) {
    feeLines.clear();
    feeLines.addAll(lines);
  }
}
