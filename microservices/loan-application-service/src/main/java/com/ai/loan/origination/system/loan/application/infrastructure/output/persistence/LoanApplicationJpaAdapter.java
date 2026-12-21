package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationByIdPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** JPA adapter implementing the loan application output ports. */
@Repository
class LoanApplicationJpaAdapter
    implements ActiveApplicationCheckPort, SaveLoanApplicationPort, FindLoanApplicationByIdPort {

  private static final Set<ApplicationStatus> ACTIVE_STATUSES =
      Set.of(
          ApplicationStatus.SUBMITTED,
          ApplicationStatus.ASSESSING,
          ApplicationStatus.PENDING_APPROVAL);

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
            application.getBorrowerId(),
            application.getFullName(),
            application.getEmail(),
            application.getPhone(),
            application.getDateOfBirth(),
            application.getMaskedSsn(),
            application.getSsn(),
            application.getPropertyId(),
            application.getLoanAmount(),
            application.getLoanPurpose(),
            toApiStatus(application.getStatus()),
            application.getCreatedAt()));
  }

  @Override
  public Optional<LoanApplication> findById(UUID id) {
    return repository
        .findById(id)
        .map(
            e ->
                LoanApplication.reconstitute(
                    e.getId(),
                    e.getApplicationNumber(),
                    e.getFullName(),
                    e.getEmail(),
                    e.getPhone(),
                    e.getDateOfBirth(),
                    e.getMaskedSsn(),
                    e.getBorrowerId(),
                    e.getPropertyId(),
                    e.getLoanAmount(),
                    e.getLoanPurpose(),
                    toDomainStatus(e.getStatus()),
                    e.getCreatedAt()));
  }

  private static ApplicationStatus toApiStatus(LoanApplicationStatus status) {
    return ApplicationStatus.valueOf(status.name());
  }

  private static LoanApplicationStatus toDomainStatus(ApplicationStatus status) {
    return LoanApplicationStatus.valueOf(status.name());
  }
}
