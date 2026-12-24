package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;

/** Output port for retrieving a borrower's financial data. */
public interface FinancialDataGatewayPort {

  /** Returns the financial data for the borrower using the pre-fetched loan application data. */
  FinancialData getFinancialData(LoanApplicationData loanApplication);
}
