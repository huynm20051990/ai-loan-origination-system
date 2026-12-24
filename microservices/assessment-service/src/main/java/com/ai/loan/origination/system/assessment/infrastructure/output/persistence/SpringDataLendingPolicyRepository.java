package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link LendingPolicyJpaEntity}. */
public interface SpringDataLendingPolicyRepository
    extends JpaRepository<LendingPolicyJpaEntity, UUID> {

  /** Returns all entities where {@code active = true}. */
  List<LendingPolicyJpaEntity> findByActiveTrue();
}
