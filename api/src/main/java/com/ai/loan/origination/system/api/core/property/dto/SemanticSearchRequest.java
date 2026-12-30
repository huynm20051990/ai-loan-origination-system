package com.ai.loan.origination.system.api.core.property.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/** Request body for a semantic property search. */
public record SemanticSearchRequest(@NotBlank String query, @Min(1) @Max(50) Integer limit) {

  /** Returns the effective limit, defaulting to 10 when the caller omitted the field. */
  public int effectiveLimit() {
    return limit != null ? limit : 10;
  }
}
