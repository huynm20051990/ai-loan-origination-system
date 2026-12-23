package com.ai.loan.origination.system.api.core.assessment.dto;

import java.math.BigDecimal;

/** Employment history data returned in an {@link AssessmentResponse}. */
public record EmploymentHistoryData(
    String currentEmployer, int yearsEmployed, BigDecimal annualSalary) {}
