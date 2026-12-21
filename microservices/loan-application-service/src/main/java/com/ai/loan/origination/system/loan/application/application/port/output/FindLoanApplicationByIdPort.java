package com.ai.loan.origination.system.loan.application.application.port.output;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.Optional;
import java.util.UUID;

/** Output port for retrieving a loan application by its primary key. */
@FunctionalInterface
public interface FindLoanApplicationByIdPort {

  /** Returns the application with the given id, or empty if not found. */
  Optional<LoanApplication> findById(UUID id);
}
