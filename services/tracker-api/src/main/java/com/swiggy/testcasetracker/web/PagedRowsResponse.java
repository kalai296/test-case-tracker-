package com.swiggy.testcasetracker.web;

import java.util.List;

/** Paginated response for {@code GET /api/tracker/rows}. */
public record PagedRowsResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean hasNext,
        boolean hasPrev
) {}
