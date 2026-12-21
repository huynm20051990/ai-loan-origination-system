package com.ai.loan.origination.system.api.core.loan.application.dto;

/** Lifecycle statuses for a loan application. */
public enum ApplicationStatus {
  SUBMITTED,
  ASSESSING,
  CONDITIONALLY_APPROVED,
  APPROVED,
  DENIED,
  CLOSED
}
