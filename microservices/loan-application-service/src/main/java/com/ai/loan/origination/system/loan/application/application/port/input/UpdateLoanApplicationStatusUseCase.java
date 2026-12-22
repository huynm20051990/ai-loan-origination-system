package com.ai.loan.origination.system.loan.application.application.port.input;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.util.UUID;

/** Input port for transitioning a loan application to the next status in the workflow. */
@FunctionalInterface
public interface UpdateLoanApplicationStatusUseCase {

  /**
   * Transitions the loan application to {@code targetStatus}.
   *
   * @throws com.ai.loan.origination.system.util.exception.ResourceNotFoundException if no
   *     application exists with the given id
   * @throws com.ai.loan.origination.system.util.exception.InvalidStateTransitionException if the
   *     transition is not permitted by the state machine, or if a reason is required (INELIGIBLE /
   *     DENIED) but not provided
   */
  UpdateStatusResult updateStatus(
      UUID id, LoanApplicationStatus targetStatus, @Nullable String reason);
}
