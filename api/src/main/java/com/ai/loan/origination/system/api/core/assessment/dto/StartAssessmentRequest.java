package com.ai.loan.origination.system.api.core.assessment.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Request body for starting an automated underwriting assessment. */
public record StartAssessmentRequest(@NotNull UUID loanApplicationId) {}
