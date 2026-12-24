package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;

/** Secondary port — performs identity verification for a loan applicant. */
public interface IdentityCheckGatewayPort {

  /**
   * Verifies the identity of the borrower using the pre-fetched loan application data.
   *
   * @param loanApplication the loan application snapshot containing borrower PII
   * @return {@code true} if identity verification passed, {@code false} otherwise
   */
  boolean checkIdentity(LoanApplicationData loanApplication);
}
