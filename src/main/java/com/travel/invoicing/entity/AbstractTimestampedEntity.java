package com.travel.invoicing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.Generated;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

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
