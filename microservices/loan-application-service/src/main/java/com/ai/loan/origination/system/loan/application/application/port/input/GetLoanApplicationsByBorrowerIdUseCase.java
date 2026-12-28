package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.List;

/** Use case for retrieving all loan applications owned by a borrower. */
public interface GetLoanApplicationsByBorrowerIdUseCase {

  /** Returns all applications for the given borrower, newest first. */
  List<LoanApplication> getByBorrowerId(String borrowerId);
}
