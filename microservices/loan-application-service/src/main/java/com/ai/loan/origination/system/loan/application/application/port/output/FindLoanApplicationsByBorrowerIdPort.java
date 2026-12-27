package com.ai.loan.origination.system.loan.application.application.port.output;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.List;

/** Output port for retrieving all loan applications belonging to a borrower. */
public interface FindLoanApplicationsByBorrowerIdPort {

  /**
   * Returns all loan applications submitted by the given borrower, ordered by creation time
   * descending.
   */
  List<LoanApplication> findByBorrowerId(String borrowerId);
}
