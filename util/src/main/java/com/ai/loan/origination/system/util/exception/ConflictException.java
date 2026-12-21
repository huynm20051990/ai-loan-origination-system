package com.ai.loan.origination.system.util.exception;

/** Thrown when a request conflicts with the current state of a resource. Maps to HTTP 409. */
public class ConflictException extends RuntimeException {

  public ConflictException(String message) {
    super(message);
  }
}
