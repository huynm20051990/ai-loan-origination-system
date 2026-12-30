package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.SearchConstraints;
import org.springframework.stereotype.Component;

/** Fallback {@link SearchConstraintExtractor} that always returns no-filter constraints. */
@Component
public class NoOpSearchConstraintExtractor implements SearchConstraintExtractor {

  @Override
  public SearchConstraints extractConstraints(String query) {
    return SearchConstraints.noFilter(query);
  }
}
