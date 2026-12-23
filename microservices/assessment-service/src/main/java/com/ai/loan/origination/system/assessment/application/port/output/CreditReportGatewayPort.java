package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import java.util.UUID;

/** Output port for retrieving a borrower's credit report. */
public interface CreditReportGatewayPort {

  /** Returns the credit report for the borrower associated with the given loan application. */
  CreditReport getCreditReport(UUID loanApplicationId);
}
