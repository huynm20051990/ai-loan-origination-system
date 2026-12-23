package com.ai.loan.origination.system.api.core.assessment.dto;

import java.math.BigDecimal;

/** Credit report data returned in an {@link AssessmentResponse}. */
public record CreditReportData(int creditScore, BigDecimal totalDebt, int openAccounts) {}
