package com.ai.loan.origination.system.loan.application.application.port.output;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import jakarta.annotation.Nullable;
import java.util.List;

/** Output port for querying loan applications by status with paging. */
public interface FindLoanApplicationsByStatusPort {

  /**
   * Returns a page of loan applications. When {@code status} is {@code null}, all applications are
   * included.
   */
  List<LoanApplication> findByStatus(@Nullable String status, int page, int size);

  /** Returns the total number of applications matching the given status (null = all). */
  long countByStatus(@Nullable String status);
}
