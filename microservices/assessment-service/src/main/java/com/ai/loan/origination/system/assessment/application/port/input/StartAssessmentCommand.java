package com.ai.loan.origination.system.assessment.application.port.input;

import java.util.UUID;

/** Command to start the assessment workflow for a loan application. */
public record StartAssessmentCommand(UUID loanApplicationId, String callerId) {}
