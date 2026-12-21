package com.ai.loan.origination.system.loan.application.application.port.output;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;

/** Outbound port for persisting a new loan application. */
@FunctionalInterface
public interface SaveLoanApplicationPort {

  /** Persists the given loan application. */
  void save(LoanApplication application);
}
