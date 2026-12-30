package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.SearchConstraints;

/** Fallback {@link SearchConstraintExtractor} that always returns no-filter constraints. */
public class NoOpSearchConstraintExtractor implements SearchConstraintExtractor {

  @Override
  public SearchConstraints extractConstraints(String query) {
    return SearchConstraints.noFilter(query);
  }
}
