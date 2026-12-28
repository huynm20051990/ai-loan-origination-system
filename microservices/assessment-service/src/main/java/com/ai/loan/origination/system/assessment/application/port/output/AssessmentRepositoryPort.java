package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import java.util.Optional;
import java.util.UUID;

/** Secondary port — persists and retrieves {@link Assessment} records. */
public interface AssessmentRepositoryPort {

  /** Saves the given assessment, overwriting any previous record with the same ID. */
  void save(Assessment assessment);

  /**
   * Finds an assessment by its unique identifier.
   *
   * @param assessmentId the ID to look up
   * @return an {@link Optional} containing the assessment, or empty if not found
   */
  Optional<Assessment> findById(UUID assessmentId);

  /**
   * Finds an assessment by the loan application it belongs to.
   *
   * @param loanApplicationId the loan application ID to look up
   * @return an {@link Optional} containing the assessment, or empty if not found
   */
  Optional<Assessment> findByLoanApplicationId(UUID loanApplicationId);
}
