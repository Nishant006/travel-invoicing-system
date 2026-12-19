package com.travel.invoicing.repository;

import org.springframework.data.domain.ScrollPosition;

/**
 * Maps the API's {@code offset} (rows to skip, D16) onto Spring Data's offset scrolling, whose
 * {@code ScrollPosition.offset(n)} means "continue after row {@code n}" (zero-based).
 */
public final class ScrollPositionUtils {

  private ScrollPositionUtils() {}

  public static ScrollPosition skipping(long rows) {
    if (rows < 0) {
      throw new IllegalArgumentException("rows must be >= 0");
    }
    return rows == 0 ? ScrollPosition.offset() : ScrollPosition.offset(rows - 1);
  }
}
