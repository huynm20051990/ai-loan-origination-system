package com.ai.loan.origination.system.api.core.loan.application.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Borrower PII returned only for the SUBMITTED → ASSESSING transition. The SSN is unmasked so
 * assessment-service can pass it to third-party APIs (e.g. credit bureau).
 */
public record BorrowerProfile(
    String fullName,
    String email,
    @Nullable String phone,
    LocalDate dateOfBirth,
    String ssn,
    UUID propertyId,
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal loanAmount,
    @Nullable String loanPurpose) {}
