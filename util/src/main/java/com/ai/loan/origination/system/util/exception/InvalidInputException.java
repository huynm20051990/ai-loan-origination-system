package com.ai.loan.origination.system.util.exception;

import java.util.List;

/** Thrown when domain validation fails. Carries field-level violation details. Maps to HTTP 400. */
public class InvalidInputException extends RuntimeException {

  private final List<FieldError> errors;

  /** A single field-level validation violation. */
  public record FieldError(String field, String message) {}

  public InvalidInputException(String message, List<FieldError> errors) {
    super(message);
    this.errors = List.copyOf(errors);
  }

  public InvalidInputException(String message) {
    this(message, List.of());
  }

  public List<FieldError> getErrors() {
    return errors;
  }
}
