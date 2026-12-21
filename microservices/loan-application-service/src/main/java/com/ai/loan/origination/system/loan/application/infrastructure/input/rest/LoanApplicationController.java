package com.ai.loan.origination.system.loan.application.infrastructure.input.rest;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.api.core.loan.application.v1.LoanApplicationAPI;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationCommand;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

/** REST controller for loan application operations. */
@RestController
public class LoanApplicationController implements LoanApplicationAPI {

  private final SubmitLoanApplicationUseCase submitLoanApplicationUseCase;
  private final GetLoanApplicationUseCase getLoanApplicationUseCase;

  /** Creates the controller with its required use cases. */
  public LoanApplicationController(
      SubmitLoanApplicationUseCase submitLoanApplicationUseCase,
      GetLoanApplicationUseCase getLoanApplicationUseCase) {
    this.submitLoanApplicationUseCase = submitLoanApplicationUseCase;
    this.getLoanApplicationUseCase = getLoanApplicationUseCase;
  }

  @Override
  public LoanApplicationResponse submitLoanApplication(SubmitLoanApplicationRequest request) {
    SubmitLoanApplicationCommand command =
        new SubmitLoanApplicationCommand(
            request.fullName(),
            request.email(),
            request.phone(),
            request.dateOfBirth(),
            request.ssn(),
            request.propertyId(),
            request.loanAmount(),
            request.loanPurpose());
    return toResponse(submitLoanApplicationUseCase.submit(command, currentBorrowerId()));
  }

  @Override
  public LoanApplicationResponse getLoanApplication(UUID id) {
    return toResponse(getLoanApplicationUseCase.get(id, currentBorrowerId()));
  }

  private LoanApplicationResponse toResponse(LoanApplication app) {
    return new LoanApplicationResponse(
        app.getId(),
        app.getApplicationNumber(),
        app.getFullName(),
        app.getEmail(),
        app.getPhone(),
        app.getDateOfBirth(),
        app.getMaskedSsn(),
        app.getPropertyId(),
        app.getLoanAmount().setScale(2, RoundingMode.HALF_UP),
        app.getLoanPurpose(),
        ApplicationStatus.valueOf(app.getStatus().name()),
        app.getCreatedAt());
  }

  private String currentBorrowerId() {
    Authentication auth =
        Objects.requireNonNull(
            SecurityContextHolder.getContext().getAuthentication(),
            "No authentication in security context");
    return auth.getName();
  }
}
