package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.UUID;

/** Use case for a banker to retrieve a single loan application without an ownership check. */
public interface GetLoanApplicationForBankerUseCase {

  /** Returns the application with the given id, or throws {@code ResourceNotFoundException}. */
  LoanApplication getForBanker(UUID id);
}
