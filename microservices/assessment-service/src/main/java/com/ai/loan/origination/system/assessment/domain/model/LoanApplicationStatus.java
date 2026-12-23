package com.ai.loan.origination.system.assessment.domain.model;

/** The possible statuses of a loan application, as seen by the assessment service. */
public enum LoanApplicationStatus {
  SUBMITTED,
  ASSESSING,
  PENDING_APPROVAL,
  INELIGIBLE,
  APPROVED,
  DENIED
}
