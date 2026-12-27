package com.ai.loan.origination.system.assessment.application.service;

import com.ai.loan.origination.system.assessment.application.port.input.FindAssessmentByApplicationUseCase;
import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Retrieves a persisted assessment by the associated loan application identifier. */
@Service
public class FindAssessmentByApplicationService implements FindAssessmentByApplicationUseCase {

  private final AssessmentRepositoryPort assessmentRepository;

  /** Creates the service with the required repository port. */
  public FindAssessmentByApplicationService(AssessmentRepositoryPort assessmentRepository) {
    this.assessmentRepository = assessmentRepository;
  }

  @Override
  public Assessment findByLoanApplicationId(UUID loanApplicationId) {
    return assessmentRepository
        .findByLoanApplicationId(loanApplicationId)
        .orElseThrow(
            () ->
                new ResourceNotFoundException(
                    "Assessment for loan application " + loanApplicationId + " not found"));
  }
}
