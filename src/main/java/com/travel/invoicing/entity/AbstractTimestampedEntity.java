package com.travel.invoicing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import org.hibernate.annotations.Generated;
import org.springframework.data.domain.Persistable;

/**
 * Aggregate root with a server-assigned string id (D10) and a database-generated {@code created_at}
 * (D35), read back on insert. A row is new until that value exists, which lets Spring Data {@code
 * save} insert directly instead of merging (which would first SELECT by the assigned id).
 */
@MappedSuperclass
public abstract class AbstractTimestampedEntity implements Persistable<String> {

  @Id
  @Column(name = "id", nullable = false, updatable = false, length = 40)
  private String id;

  @Generated
  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private Instant createdAt;

  protected AbstractTimestampedEntity() {}

  protected AbstractTimestampedEntity(String id) {
    this.id = id;
  }

  @Override
  public String getId() {
    return id;
  }

  @Override
  public boolean isNew() {
    return createdAt == null;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
