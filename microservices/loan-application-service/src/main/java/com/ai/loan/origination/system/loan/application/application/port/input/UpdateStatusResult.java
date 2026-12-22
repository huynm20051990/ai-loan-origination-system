package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;

/**
 * Sealed result type for {@link UpdateLoanApplicationStatusUseCase}. The variant carries the
 * information the caller needs to decide how to present the response, without the caller having to
 * re-derive business-rule knowledge from post-transition domain state.
 */
public sealed interface UpdateStatusResult
    permits UpdateStatusResult.SubmittedToAssessing, UpdateStatusResult.StatusAdvanced {

  /** Returns the transitioned loan application. */
  LoanApplication application();

  /**
   * Returned when a {@code SUBMITTED} application is transitioned to {@code ASSESSING}. The caller
   * should include the full borrower profile (with raw SSN) in the response so assessment-service
   * can pass PII to third-party APIs.
   */
  record SubmittedToAssessing(LoanApplication application) implements UpdateStatusResult {}

  /**
   * Returned for all other permitted transitions. The caller should omit the borrower profile from
   * the response.
   */
  record StatusAdvanced(LoanApplication application) implements UpdateStatusResult {}
}
