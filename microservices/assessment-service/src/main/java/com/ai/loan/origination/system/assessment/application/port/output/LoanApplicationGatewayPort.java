package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.util.UUID;

/** Secondary port — queries and updates the loan-application-service for application state. */
public interface LoanApplicationGatewayPort {

  /** Returns the current status of the loan application with the given ID. */
  LoanApplicationStatus getApplicationStatus(UUID loanApplicationId);

  /** Returns the Keycloak subject (user ID) of the borrower who owns the loan application. */
  String getApplicationOwnerId(UUID loanApplicationId);

  /**
   * Transitions the loan application to the given status. {@code reason} is optional and is only
   * set when transitioning to INELIGIBLE.
   */
  void transitionApplicationStatus(
      UUID loanApplicationId, LoanApplicationStatus newStatus, @Nullable String reason);
}
