package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.UpdateLoanApplicationStatusUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.UpdateStatusResult;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationByIdPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import jakarta.annotation.Nullable;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Application service that transitions a loan application through the underwriting workflow. */
@Service
public class UpdateLoanApplicationStatusService implements UpdateLoanApplicationStatusUseCase {

  private final FindLoanApplicationByIdPort findLoanApplicationByIdPort;
  private final SaveLoanApplicationPort saveLoanApplicationPort;

  public UpdateLoanApplicationStatusService(
      FindLoanApplicationByIdPort findLoanApplicationByIdPort,
      SaveLoanApplicationPort saveLoanApplicationPort) {
    this.findLoanApplicationByIdPort = findLoanApplicationByIdPort;
    this.saveLoanApplicationPort = saveLoanApplicationPort;
  }

  @Override
  public UpdateStatusResult updateStatus(
      UUID id, LoanApplicationStatus targetStatus, @Nullable String reason) {
    LoanApplication app =
        findLoanApplicationByIdPort
            .findById(id)
            .orElseThrow(
                () -> new ResourceNotFoundException("Loan application " + id + " not found"));
    boolean isSubmittedToAssessing =
        app.getStatus() == LoanApplicationStatus.SUBMITTED
            && targetStatus == LoanApplicationStatus.ASSESSING;
    LoanApplication updated = app.transitionTo(targetStatus, reason);
    saveLoanApplicationPort.save(updated);
    return isSubmittedToAssessing
        ? new UpdateStatusResult.SubmittedToAssessing(updated)
        : new UpdateStatusResult.StatusAdvanced(updated);
  }
}
