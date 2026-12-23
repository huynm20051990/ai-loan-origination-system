package com.ai.loan.origination.system.assessment.domain.model;

import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.UUID;

/**
 * An assessment workflow record — tracks the automated underwriting lifecycle for one loan
 * application.
 */
public record Assessment(
    UUID id,
    UUID loanApplicationId,
    AssessmentStatus status,
    @Nullable String eligibilityReason,
    Instant createdAt,
    @Nullable Instant completedAt,
    @Nullable CreditReport creditReport,
    @Nullable EmploymentHistory employmentHistory,
    @Nullable FinancialData financialData,
    @Nullable LlmDecision llmDecision) {}
