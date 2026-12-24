package com.ai.loan.origination.system.assessment.domain.model;

/**
 * Minimal snapshot of a loan application fetched once at the start of the assessment workflow.
 * Carries all borrower PII and status needed to run the full underwriting pipeline without
 * re-fetching the loan-application-service.
 */
public record LoanApplicationData(
    LoanApplicationStatus status,
    String borrowerId,
    String fullName,
    String dateOfBirth,
    String ssn) {}
