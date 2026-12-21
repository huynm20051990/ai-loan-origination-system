package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** JPA adapter implementing the loan application output ports. */
@Repository
class LoanApplicationJpaAdapter implements ActiveApplicationCheckPort, SaveLoanApplicationPort {

  private static final Set<ApplicationStatus> ACTIVE_STATUSES =
      Set.of(
          ApplicationStatus.SUBMITTED,
          ApplicationStatus.ASSESSING,
          ApplicationStatus.CONDITIONALLY_APPROVED);

  private final LoanApplicationJpaRepository repository;

  LoanApplicationJpaAdapter(LoanApplicationJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public boolean hasActiveApplication(String borrowerSsn, UUID propertyId) {
    return repository.existsByBorrowerSsnAndPropertyIdAndStatusIn(
        borrowerSsn, propertyId, ACTIVE_STATUSES);
  }

  @Override
  public void save(LoanApplication application) {
    repository.save(
        new LoanApplicationEntity(
            application.getId(),
            application.getApplicationNumber(),
            application.getFullName(),
            application.getEmail(),
            application.getPhone(),
            application.getDateOfBirth(),
            application.getMaskedSsn(),
            application.getSsn(),
            application.getPropertyId(),
            application.getLoanAmount(),
            application.getLoanPurpose(),
            application.getStatus(),
            application.getCreatedAt()));
  }
}
