package com.travel.invoicing.dto.response;

import java.util.List;

public record PageResponse<T>(List<T> items, int limit, int offset, boolean hasMore) {}
