package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import jakarta.annotation.Nullable;

/** Use case for a banker to retrieve paginated loan applications, optionally filtered by status. */
public interface GetLoanApplicationsForBankerUseCase {

  /**
   * Returns a paginated list of loan applications. When {@code status} is {@code null}, all
   * applications are returned.
   */
  PagedResult<LoanApplication> getForBanker(@Nullable String status, int page, int size);
}
