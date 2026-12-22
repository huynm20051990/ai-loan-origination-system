package com.ai.loan.origination.system.util.exception;

/**
 * Thrown when a requested state transition is not permitted by the domain state machine. Maps to
 * HTTP 422.
 */
public class InvalidStateTransitionException extends RuntimeException {

  public InvalidStateTransitionException(String message) {
    super(message);
  }
}
