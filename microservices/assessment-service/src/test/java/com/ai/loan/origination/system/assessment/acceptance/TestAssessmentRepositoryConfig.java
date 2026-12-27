package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * In-memory stub {@link AssessmentRepositoryPort} for acceptance tests.
 *
 * <p>Backed by a {@link ConcurrentHashMap} shared across the Spring context lifetime. Since each
 * test creates a new UUID, assessments from prior tests do not interfere.
 */
@TestConfiguration
class TestAssessmentRepositoryConfig {

  @Bean
  AssessmentRepositoryPort assessmentRepositoryPort() {
    ConcurrentHashMap<UUID, Assessment> store = new ConcurrentHashMap<>();
    return new AssessmentRepositoryPort() {
      @Override
      public void save(Assessment assessment) {
        store.put(assessment.id(), assessment);
      }

      @Override
      public Optional<Assessment> findById(UUID assessmentId) {
        return Optional.ofNullable(store.get(assessmentId));
      }

      @Override
      public Optional<Assessment> findByLoanApplicationId(UUID loanApplicationId) {
        return store.values().stream()
            .filter(a -> a.loanApplicationId().equals(loanApplicationId))
            .findFirst();
      }
    };
  }
}
