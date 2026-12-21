package com.ai.loan.origination.system.api.core.loan.application.dto;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Request body for submitting a new loan application. */
public record SubmitLoanApplicationRequest(
    @NotBlank String fullName,
    @NotBlank @Email String email,
    @Nullable String phone,
    @NotNull LocalDate dateOfBirth,
    @NotBlank @Pattern(regexp = "\\d{3}-\\d{2}-\\d{4}") String ssn,
    @NotNull UUID propertyId,
    @NotNull @Positive BigDecimal loanAmount,
    @Nullable String loanPurpose) {}
