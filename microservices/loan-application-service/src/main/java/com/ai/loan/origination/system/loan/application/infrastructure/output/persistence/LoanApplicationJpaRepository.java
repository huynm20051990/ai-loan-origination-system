package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link LoanApplicationEntity}. */
interface LoanApplicationJpaRepository extends JpaRepository<LoanApplicationEntity, UUID> {

  /**
   * Returns {@code true} if any application exists for the given borrower SSN and property with one
   * of the specified statuses.
   */
  boolean existsByBorrowerSsnAndPropertyIdAndStatusIn(
      String borrowerSsn, UUID propertyId, Collection<String> statuses);

  /** Returns all applications for the given borrower, ordered by creation time descending. */
  List<LoanApplicationEntity> findByBorrowerIdOrderByCreatedAtDesc(String borrowerId);

  /** Returns a page of applications with the given status, ordered by creation time descending. */
  Page<LoanApplicationEntity> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

  /** Returns a page of all applications ordered by creation time descending. */
  Page<LoanApplicationEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

  /** Returns the count of applications with the given status. */
  long countByStatus(String status);
}
