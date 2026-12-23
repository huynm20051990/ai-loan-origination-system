package com.ai.loan.origination.system.assessment.application.port.input;

import com.ai.loan.origination.system.assessment.domain.model.Assessment;

/** Primary port — triggers the automated underwriting workflow for a loan application. */
public interface StartAssessmentUseCase {

  /** Starts the assessment workflow and returns the newly created assessment record. */
  Assessment startAssessment(StartAssessmentCommand command);
}
