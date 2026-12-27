package com.ai.loan.origination.system.assessment.application.port.input;

import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import java.util.UUID;

/** Use case for finding an assessment by its associated loan application. */
public interface FindAssessmentByApplicationUseCase {

  /** Returns the assessment for the given loan application, or throws ResourceNotFoundException. */
  Assessment findByLoanApplicationId(UUID loanApplicationId);
}
