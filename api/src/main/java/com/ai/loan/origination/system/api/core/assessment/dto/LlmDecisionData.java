package com.ai.loan.origination.system.api.core.assessment.dto;

/** Response data for the LLM eligibility decision. */
public record LlmDecisionData(boolean eligible, String reason) {}
