package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationCommand;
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
  public LoanApplication submit(SubmitLoanApplicationCommand command, String borrowerId) {
    if (!propertyLookupPort.exists(command.propertyId())) {
      throw new ResourceNotFoundException("Property " + command.propertyId() + " not found");
    }

    if (activeApplicationCheckPort.hasActiveApplication(command.ssn(), command.propertyId())) {
      throw new ConflictException(
          "Borrower already has an active application for property " + command.propertyId());
    }

    LoanApplication application =
        new LoanApplication(
            borrowerId,
            command.fullName(),
            command.email(),
            command.phone(),
            command.dateOfBirth(),
            command.ssn(),
            command.propertyId(),
            command.loanAmount(),
            command.loanPurpose());

    saveLoanApplicationPort.save(application);

    return application;
  }
}
