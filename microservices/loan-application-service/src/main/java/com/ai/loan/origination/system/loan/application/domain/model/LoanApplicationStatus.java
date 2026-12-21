package com.ai.loan.origination.system.loan.application.domain.model;

/** Lifecycle statuses for a loan application — pure domain enum, no framework annotations. */
public enum LoanApplicationStatus {
  SUBMITTED,
  ASSESSING,
  INELIGIBLE,
  PENDING_APPROVAL,
  APPROVED,
  DENIED,
  CLOSED
}
