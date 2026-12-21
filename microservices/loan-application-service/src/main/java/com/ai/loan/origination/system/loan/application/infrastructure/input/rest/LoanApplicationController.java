package com.ai.loan.origination.system.loan.application.infrastructure.input.rest;

import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.api.core.loan.application.v1.LoanApplicationAPI;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationUseCase;
import org.springframework.web.bind.annotation.RestController;

/** REST controller for loan application operations. */
@RestController
public class LoanApplicationController implements LoanApplicationAPI {

  private final SubmitLoanApplicationUseCase submitLoanApplicationUseCase;

  /** Creates the controller with its required use case. */
  public LoanApplicationController(SubmitLoanApplicationUseCase submitLoanApplicationUseCase) {
    this.submitLoanApplicationUseCase = submitLoanApplicationUseCase;
  }

  @Override
  public LoanApplicationResponse submitLoanApplication(SubmitLoanApplicationRequest request) {
    return submitLoanApplicationUseCase.submit(request);
  }
}
