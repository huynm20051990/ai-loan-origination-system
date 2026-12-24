package com.ai.loan.origination.system.assessment.domain.model;

import java.math.BigDecimal;

/** Credit report data gathered from the Credit Report API. */
public record CreditReport(int creditScore, BigDecimal totalDebt, int openAccounts) {}
