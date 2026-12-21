package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.UUID;

/** Input port for retrieving a single loan application by its id. */
@FunctionalInterface
public interface GetLoanApplicationUseCase {

  /**
   * Returns the domain object for the application with the given id.
   *
   * @throws com.ai.loan.origination.system.util.exception.ForbiddenException if the application
   *     exists but is owned by a different borrower
   * @throws com.ai.loan.origination.system.util.exception.ResourceNotFoundException if no
   *     application exists with the given id
   */
  LoanApplication get(UUID id, String requestingBorrowerId);
}
