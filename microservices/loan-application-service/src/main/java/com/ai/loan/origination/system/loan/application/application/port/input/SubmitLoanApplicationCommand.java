package com.ai.loan.origination.system.loan.application.application.port.input;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Application-layer command carrying the borrower-supplied fields for a new loan application. */
public record SubmitLoanApplicationCommand(
    String fullName,
    String email,
    @Nullable String phone,
    LocalDate dateOfBirth,
    String ssn,
    UUID propertyId,
    BigDecimal loanAmount,
    @Nullable String loanPurpose) {}
