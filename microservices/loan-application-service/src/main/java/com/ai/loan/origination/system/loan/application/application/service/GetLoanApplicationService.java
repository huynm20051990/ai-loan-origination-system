package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationByIdPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Application service that retrieves a loan application by its primary key. */
@Service
public class GetLoanApplicationService implements GetLoanApplicationUseCase {

  private final FindLoanApplicationByIdPort findLoanApplicationByIdPort;

  public GetLoanApplicationService(FindLoanApplicationByIdPort findLoanApplicationByIdPort) {
    this.findLoanApplicationByIdPort = findLoanApplicationByIdPort;
  }

  @Override
  public LoanApplication get(UUID id, String requestingBorrowerId) {
    LoanApplication app =
        findLoanApplicationByIdPort
            .findById(id)
            .orElseThrow(
                () -> new ResourceNotFoundException("Loan application " + id + " not found"));
    if (!app.getBorrowerId().equals(requestingBorrowerId)) {
      throw new ForbiddenException("Access denied");
    }
    return app;
  }
}
