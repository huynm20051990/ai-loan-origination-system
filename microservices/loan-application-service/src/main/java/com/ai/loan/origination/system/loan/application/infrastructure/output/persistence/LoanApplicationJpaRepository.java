package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link LoanApplicationEntity}. */
interface LoanApplicationJpaRepository extends JpaRepository<LoanApplicationEntity, UUID> {

  /**
   * Returns {@code true} if any application exists for the given borrower SSN and property with one
   * of the specified statuses.
   */
  boolean existsByBorrowerSsnAndPropertyIdAndStatusIn(
      String borrowerSsn, UUID propertyId, Collection<ApplicationStatus> statuses);
}
