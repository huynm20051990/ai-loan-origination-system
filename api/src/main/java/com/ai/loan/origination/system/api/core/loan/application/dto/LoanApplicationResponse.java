package com.ai.loan.origination.system.api.core.loan.application.dto;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response body for a loan application. SSN is always masked. */
public record LoanApplicationResponse(
    UUID id,
    UUID applicationNumber,
    String fullName,
    String email,
    @Nullable String phone,
    LocalDate dateOfBirth,
    String ssn,
    UUID propertyId,
    BigDecimal loanAmount,
    @Nullable String loanPurpose,
    ApplicationStatus status,
    LocalDateTime createdAt) {}
