package com.ai.loan.origination.system.property.model;

/** Structured constraints extracted from a natural language query. */
public record SearchConstraints(String filterExpression, String semanticQuery) {

  /** Returns constraints with no filter — the full query is used for semantic search. */
  public static SearchConstraints noFilter(String query) {
    return new SearchConstraints("", query);
  }

  /** Returns true if a filter expression was extracted. */
  public boolean hasFilter() {
    return filterExpression != null && !filterExpression.isBlank();
  }
}
