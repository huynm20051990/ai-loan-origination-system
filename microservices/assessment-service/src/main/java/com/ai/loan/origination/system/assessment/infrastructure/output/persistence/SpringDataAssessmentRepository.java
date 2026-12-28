package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link AssessmentJpaEntity}. */
interface SpringDataAssessmentRepository extends JpaRepository<AssessmentJpaEntity, UUID> {

  /** Returns the most recent assessment entity associated with the given loan application ID. */
  Optional<AssessmentJpaEntity> findFirstByLoanApplicationIdOrderByCreatedAtDesc(
      UUID loanApplicationId);
}
