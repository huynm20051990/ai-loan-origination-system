package com.ai.loan.origination.system.api.core.loan.application.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response body for a loan application. SSN is always masked. */
public record LoanApplicationResponse(
    UUID id,
    String applicationNumber,
    String borrowerId,
    String fullName,
    String email,
    @Nullable String phone,
    LocalDate dateOfBirth,
    String ssn,
    UUID propertyId,
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal loanAmount,
    @Nullable String loanPurpose,
    ApplicationStatus status,
    LocalDateTime createdAt) {}
