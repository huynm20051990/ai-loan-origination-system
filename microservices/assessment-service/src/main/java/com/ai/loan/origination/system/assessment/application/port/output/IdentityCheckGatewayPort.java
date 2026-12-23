package com.ai.loan.origination.system.assessment.application.port.output;

import java.util.UUID;

/** Secondary port — performs identity verification for a loan applicant. */
public interface IdentityCheckGatewayPort {

  /**
   * Verifies the identity of the borrower associated with the given loan application.
   *
   * @param loanApplicationId the ID of the loan application whose borrower is to be verified
   * @return {@code true} if identity verification passed, {@code false} otherwise
   */
  boolean checkIdentity(UUID loanApplicationId);
}
