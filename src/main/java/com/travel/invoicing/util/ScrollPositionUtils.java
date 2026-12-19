package com.travel.invoicing.util;

import org.springframework.data.domain.ScrollPosition;

public final class ScrollPositionUtils {

    private ScrollPositionUtils() {}

    public static ScrollPosition skipping(long rows) {
        if (rows < 0) {
            throw new IllegalArgumentException("rows must be >= 0");
        }
        return rows == 0 ? ScrollPosition.offset() : ScrollPosition.offset(rows - 1);
    }
}
