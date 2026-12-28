package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationByIdPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Application service that retrieves a single loan application for banker review. */
@Service
public class GetLoanApplicationForBankerService implements GetLoanApplicationForBankerUseCase {

  private final FindLoanApplicationByIdPort findLoanApplicationByIdPort;

  public GetLoanApplicationForBankerService(
      FindLoanApplicationByIdPort findLoanApplicationByIdPort) {
    this.findLoanApplicationByIdPort = findLoanApplicationByIdPort;
  }

  @Override
  public LoanApplication getForBanker(UUID id) {
    return findLoanApplicationByIdPort
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Loan application " + id + " not found"));
  }
}
