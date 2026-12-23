package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import java.util.UUID;

/** Output port for retrieving a borrower's financial data. */
public interface FinancialDataGatewayPort {

  /** Returns the financial data for the borrower associated with the given loan application. */
  FinancialData getFinancialData(UUID loanApplicationId);
}
