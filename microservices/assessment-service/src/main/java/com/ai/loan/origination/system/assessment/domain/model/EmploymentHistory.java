package com.ai.loan.origination.system.assessment.domain.model;

import java.math.BigDecimal;

/** Employment history data gathered from the Employment History API. */
public record EmploymentHistory(
    String currentEmployer, int yearsEmployed, BigDecimal annualSalary) {}
