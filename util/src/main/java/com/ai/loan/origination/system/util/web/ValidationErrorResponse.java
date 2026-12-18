package com.ai.loan.origination.system.util.web;

import java.util.List;

/** Standard error response body for 4xx validation failures. */
public record ValidationErrorResponse(int status, String error, List<FieldViolation> violations) {
  /** A single field-level constraint violation. */
  public record FieldViolation(String field, String message) {}
}
