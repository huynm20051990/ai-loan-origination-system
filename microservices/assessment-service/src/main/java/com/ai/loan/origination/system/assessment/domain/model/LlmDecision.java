package com.ai.loan.origination.system.assessment.domain.model;

/**
 * The structured eligibility decision returned by the LLM after evaluating applicant data against
 * lending policies.
 */
public record LlmDecision(boolean eligible, String reason) {}
