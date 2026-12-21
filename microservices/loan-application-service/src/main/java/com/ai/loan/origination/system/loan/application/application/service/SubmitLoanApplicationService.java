package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.PropertyLookupPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.util.exception.ConflictException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

/** Orchestrates loan application submission. */
@Service
public class SubmitLoanApplicationService implements SubmitLoanApplicationUseCase {

  private final PropertyLookupPort propertyLookupPort;
  private final ActiveApplicationCheckPort activeApplicationCheckPort;
  private final SaveLoanApplicationPort saveLoanApplicationPort;

  /** Creates a new service with the required output ports. */
  public SubmitLoanApplicationService(
      PropertyLookupPort propertyLookupPort,
      ActiveApplicationCheckPort activeApplicationCheckPort,
      SaveLoanApplicationPort saveLoanApplicationPort) {
    this.propertyLookupPort = propertyLookupPort;
    this.activeApplicationCheckPort = activeApplicationCheckPort;
    this.saveLoanApplicationPort = saveLoanApplicationPort;
  }

  @Override
  public LoanApplicationResponse submit(SubmitLoanApplicationRequest request) {
    if (!propertyLookupPort.exists(request.propertyId())) {
      throw new ResourceNotFoundException("Property " + request.propertyId() + " not found");
    }

    if (activeApplicationCheckPort.hasActiveApplication(request.ssn(), request.propertyId())) {
      throw new ConflictException(
          "Borrower already has an active application for property " + request.propertyId());
    }

    LoanApplication application =
        new LoanApplication(
            request.fullName(),
            request.email(),
            request.phone(),
            request.dateOfBirth(),
            request.ssn(),
            request.propertyId(),
            request.loanAmount(),
            request.loanPurpose());

    saveLoanApplicationPort.save(application);

    return new LoanApplicationResponse(
        application.getId(),
        application.getApplicationNumber(),
        application.getFullName(),
        application.getEmail(),
        application.getPhone(),
        application.getDateOfBirth(),
        application.getMaskedSsn(),
        application.getPropertyId(),
        application.getLoanAmount(),
        application.getLoanPurpose(),
        application.getStatus(),
        application.getCreatedAt());
  }
}
