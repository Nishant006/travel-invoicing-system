package com.travel.invoicing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

@Embeddable
public record TaxLineEmbeddable(
        @Column(name = "name", nullable = false) String name,
        @Column(name = "rate", precision = 9, scale = 6) BigDecimal rate,

        @Column(name = "amount", nullable = false, precision = 19, scale = 2)
        BigDecimal amount) {}
