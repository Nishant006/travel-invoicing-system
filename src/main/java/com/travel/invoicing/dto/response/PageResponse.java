package com.travel.invoicing.dto.response;

import java.util.List;

/** Bounded page (brief L175-176, D16); {@code has_more} replaces a {@code COUNT(*)}. */
public record PageResponse<T>(List<T> items, int limit, int offset, boolean hasMore) {}
