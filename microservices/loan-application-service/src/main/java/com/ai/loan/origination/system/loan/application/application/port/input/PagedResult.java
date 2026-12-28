package com.ai.loan.origination.system.loan.application.application.port.input;

import java.util.List;

/** Paginated result returned by use cases — framework-agnostic. */
public record PagedResult<T>(
    List<T> content, int page, int size, long totalElements, int totalPages) {}
