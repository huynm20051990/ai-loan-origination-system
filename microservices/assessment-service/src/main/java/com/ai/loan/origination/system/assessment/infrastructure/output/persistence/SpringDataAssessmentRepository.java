package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link AssessmentJpaEntity}. */
interface SpringDataAssessmentRepository extends JpaRepository<AssessmentJpaEntity, UUID> {}
