package com.ai.loan.origination.system.api.core.assessment.dto;

import java.math.BigDecimal;

/** Financial data returned in an {@link AssessmentResponse}. */
public record FinancialData(
    BigDecimal monthlyIncome, BigDecimal monthlyExpenses, BigDecimal assets) {}
