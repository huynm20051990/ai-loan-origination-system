package com.ai.loan.origination.system.assessment.application.port.input;

import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import java.util.UUID;

/** Primary port — retrieves an existing assessment by its unique identifier. */
public interface GetAssessmentUseCase {

  /**
   * Retrieves the assessment with the given ID.
   *
   * @param assessmentId the ID of the assessment to retrieve
   * @return the assessment record
   * @throws com.ai.loan.origination.system.util.exception.ResourceNotFoundException if no
   *     assessment exists with the given ID
   */
  Assessment getAssessment(UUID assessmentId);
}
