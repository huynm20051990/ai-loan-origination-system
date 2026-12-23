package com.ai.loan.origination.system.assessment.domain.model;

/** The lifecycle status of an assessment workflow. */
public enum AssessmentStatus {
  /** Workflow is in progress — data is being gathered. */
  ASSESSING,
  /** LLM deemed the applicant eligible; loan application moved to PENDING_APPROVAL. */
  ELIGIBLE,
  /** Identity check failed or LLM deemed ineligible; loan application moved to INELIGIBLE. */
  INELIGIBLE,
  /** A third-party API or the LLM returned an error; borrower may retry. */
  FAILED
}
