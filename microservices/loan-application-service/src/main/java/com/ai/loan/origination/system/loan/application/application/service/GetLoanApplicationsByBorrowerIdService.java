package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsByBorrowerIdUseCase;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationsByBorrowerIdPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.List;
import org.springframework.stereotype.Service;

/** Application service that retrieves all loan applications for a borrower. */
@Service
public class GetLoanApplicationsByBorrowerIdService
    implements GetLoanApplicationsByBorrowerIdUseCase {

  private final FindLoanApplicationsByBorrowerIdPort findLoanApplicationsByBorrowerIdPort;

  public GetLoanApplicationsByBorrowerIdService(
      FindLoanApplicationsByBorrowerIdPort findLoanApplicationsByBorrowerIdPort) {
    this.findLoanApplicationsByBorrowerIdPort = findLoanApplicationsByBorrowerIdPort;
  }

  @Override
  public List<LoanApplication> getByBorrowerId(String borrowerId) {
    return findLoanApplicationsByBorrowerIdPort.findByBorrowerId(borrowerId);
  }
}
