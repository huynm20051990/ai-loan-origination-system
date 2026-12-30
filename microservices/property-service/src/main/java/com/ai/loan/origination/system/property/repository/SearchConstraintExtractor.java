package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.SearchConstraints;

/** Port for extracting structured search constraints from a natural language query. */
public interface SearchConstraintExtractor {

  /**
   * Analyses the given natural language query and returns any structured constraints that can be
   * extracted (e.g. a pgvector filter expression and a semantic query string).
   *
   * @param query the borrower's natural language search query
   * @return a {@link SearchConstraints} containing the extracted constraints; never {@code null}
   */
  SearchConstraints extractConstraints(String query);
}
