package com.ai.loan.origination.system.api.core.loan.application.dto;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;

/** Request body for updating the status of a loan application. */
public record UpdateLoanApplicationStatusRequest(
    @NotNull ApplicationStatus status, @Nullable String reason) {}
