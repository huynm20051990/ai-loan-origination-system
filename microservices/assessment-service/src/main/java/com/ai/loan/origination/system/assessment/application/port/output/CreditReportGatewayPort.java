package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;

/** Output port for retrieving a borrower's credit report. */
public interface CreditReportGatewayPort {

  /** Returns the credit report for the borrower using the pre-fetched loan application data. */
  CreditReport getCreditReport(LoanApplicationData loanApplication);
}
