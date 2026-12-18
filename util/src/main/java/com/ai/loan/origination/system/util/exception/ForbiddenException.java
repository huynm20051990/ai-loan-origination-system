package com.ai.loan.origination.system.util.exception;

/**
 * Thrown when a caller attempts an operation they are not permitted to perform. Maps to HTTP 403.
 */
public class ForbiddenException extends RuntimeException {

  public ForbiddenException(String message) {
    super(message);
  }
}
