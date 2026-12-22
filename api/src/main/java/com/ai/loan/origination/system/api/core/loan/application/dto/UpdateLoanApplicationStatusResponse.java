package com.ai.loan.origination.system.api.core.loan.application.dto;

import jakarta.annotation.Nullable;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response body for a loan application status update. */
public record UpdateLoanApplicationStatusResponse(
    UUID id,
    String applicationNumber,
    ApplicationStatus status,
    @Nullable String reason,
    LocalDateTime createdAt,
    @Nullable BorrowerProfile borrowerProfile) {}
