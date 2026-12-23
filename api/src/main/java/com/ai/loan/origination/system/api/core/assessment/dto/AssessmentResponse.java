package com.ai.loan.origination.system.api.core.assessment.dto;

import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.UUID;

/** Response body for an assessment workflow record. */
public record AssessmentResponse(
    UUID id,
    UUID loanApplicationId,
    String status,
    @Nullable String eligibilityReason,
    Instant createdAt,
    @Nullable Instant completedAt,
    @Nullable CreditReportData creditReport,
    @Nullable EmploymentHistoryData employmentHistory,
    @Nullable FinancialData financialData,
    @Nullable LlmDecisionData llmDecision) {}
