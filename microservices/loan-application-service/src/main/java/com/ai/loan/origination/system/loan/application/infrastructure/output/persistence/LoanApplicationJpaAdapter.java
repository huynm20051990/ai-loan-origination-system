package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationByIdPort;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationsByBorrowerIdPort;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationsByStatusPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/** JPA adapter implementing the loan application output ports. */
@Repository
class LoanApplicationJpaAdapter
    implements ActiveApplicationCheckPort,
        SaveLoanApplicationPort,
        FindLoanApplicationByIdPort,
        FindLoanApplicationsByBorrowerIdPort,
        FindLoanApplicationsByStatusPort {

  private static final Set<String> ACTIVE_STATUSES =
      Set.of(
          LoanApplicationStatus.SUBMITTED.name(),
          LoanApplicationStatus.ASSESSING.name(),
          LoanApplicationStatus.PENDING_APPROVAL.name());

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
            application.getReason(),
            application.getStatus().name(),
            application.getCreatedAt()));
  }

  @Override
  public Optional<LoanApplication> findById(UUID id) {
    return repository.findById(id).map(this::reconstitute);
  }

  @Override
  public List<LoanApplication> findByBorrowerId(String borrowerId) {
    return repository.findByBorrowerIdOrderByCreatedAtDesc(borrowerId).stream()
        .map(this::reconstitute)
        .collect(Collectors.toList());
  }

  @Override
  public List<LoanApplication> findByStatus(@Nullable String status, int page, int size) {
    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    Page<LoanApplicationEntity> entities =
        status != null
            ? repository.findByStatusOrderByCreatedAtDesc(status, pageable)
            : repository.findAllByOrderByCreatedAtDesc(pageable);
    return entities.getContent().stream().map(this::reconstitute).collect(Collectors.toList());
  }

  @Override
  public long countByStatus(@Nullable String status) {
    return status != null ? repository.countByStatus(status) : repository.count();
  }

  private LoanApplication reconstitute(LoanApplicationEntity e) {
    return LoanApplication.reconstitute(
        e.getId(),
        e.getApplicationNumber(),
        e.getFullName(),
        e.getEmail(),
        e.getPhone(),
        e.getDateOfBirth(),
        e.getMaskedSsn(),
        e.getBorrowerSsn(),
        e.getBorrowerId(),
        e.getPropertyId(),
        e.getLoanAmount(),
        e.getLoanPurpose(),
        e.getReason(),
        LoanApplicationStatus.valueOf(e.getStatus()),
        e.getCreatedAt());
  }
}
