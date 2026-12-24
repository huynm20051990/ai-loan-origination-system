package com.ai.loan.origination.system.assessment.application.service;

import com.ai.loan.origination.system.assessment.application.port.input.GetAssessmentUseCase;
import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Retrieves a persisted assessment by its unique identifier. */
@Service
public class GetAssessmentService implements GetAssessmentUseCase {

  private final AssessmentRepositoryPort assessmentRepository;

  /** Creates the service with the required repository port. */
  public GetAssessmentService(AssessmentRepositoryPort assessmentRepository) {
    this.assessmentRepository = assessmentRepository;
  }

  @Override
  public Assessment getAssessment(UUID assessmentId) {
    return assessmentRepository
        .findById(assessmentId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Assessment " + assessmentId + " not found"));
  }
}
