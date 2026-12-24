package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.util.UUID;

/** Secondary port — queries and updates the loan-application-service for application state. */
public interface LoanApplicationGatewayPort {

  /**
   * Fetches the loan application and returns a snapshot containing its status and all borrower PII
   * needed to run the assessment workflow.
   */
  LoanApplicationData getLoanApplication(UUID loanApplicationId);

  /**
   * Transitions the loan application to the given status. {@code reason} is optional and is only
   * set when transitioning to INELIGIBLE.
   */
  void transitionApplicationStatus(
      UUID loanApplicationId, LoanApplicationStatus newStatus, @Nullable String reason);
}
