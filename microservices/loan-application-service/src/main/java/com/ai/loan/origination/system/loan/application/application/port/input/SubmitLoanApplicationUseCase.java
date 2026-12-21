package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;

/** Primary port: submits a new loan application. */
public interface SubmitLoanApplicationUseCase {

  /** Submits the application and returns the saved response with SUBMITTED status. */
  LoanApplicationResponse submit(SubmitLoanApplicationRequest request);
}
