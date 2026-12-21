package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;

/** Primary port: submits a new loan application. */
public interface SubmitLoanApplicationUseCase {

  /**
   * Submits the application on behalf of the given borrower and returns the saved domain object
   * with SUBMITTED status.
   */
  LoanApplication submit(SubmitLoanApplicationCommand command, String borrowerId);
}
