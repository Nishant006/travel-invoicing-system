package com.travel.invoicing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/**
 * One row of {@code transaction_tax_lines}, {@code invoice_line_tax_lines} or {@code
 * invoice_tax_rollups}: the three tables share these columns (D26, D34). Position is the owning
 * list's {@code @OrderColumn}.
 */
@Embeddable
public record TaxLineEmbeddable(
    @Column(name = "name", nullable = false) String name,
    @Column(name = "rate", precision = 9, scale = 6) BigDecimal rate,
    @Column(name = "amount", nullable = false, precision = 19, scale = 2) BigDecimal amount) {}
