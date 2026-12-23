package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import java.util.UUID;

/** Output port for retrieving a borrower's employment history. */
public interface EmploymentHistoryGatewayPort {

  /** Returns the employment history for the borrower associated with the given loan application. */
  EmploymentHistory getEmploymentHistory(UUID loanApplicationId);
}
