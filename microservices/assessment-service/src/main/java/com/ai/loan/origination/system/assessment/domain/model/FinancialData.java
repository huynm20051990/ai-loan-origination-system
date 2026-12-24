package com.ai.loan.origination.system.assessment.domain.model;

import java.math.BigDecimal;

/** Financial data gathered from the Financial Data API. */
public record FinancialData(
    BigDecimal monthlyIncome, BigDecimal monthlyExpenses, BigDecimal assets) {}
