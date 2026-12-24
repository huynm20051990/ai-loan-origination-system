package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;

/** Output port for retrieving a borrower's employment history. */
public interface EmploymentHistoryGatewayPort {

  /**
   * Returns the employment history for the borrower using the pre-fetched loan application data.
   */
  EmploymentHistory getEmploymentHistory(LoanApplicationData loanApplication);
}
