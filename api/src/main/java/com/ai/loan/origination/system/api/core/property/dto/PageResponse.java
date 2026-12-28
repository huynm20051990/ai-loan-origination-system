package com.ai.loan.origination.system.api.core.property.dto;

import java.util.List;

/** Generic paginated response envelope returned by list endpoints. */
public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages) {}
