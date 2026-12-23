package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** JPA entity mapping to the {@code assessment} table. */
@Entity
@Table(name = "assessment")
class AssessmentJpaEntity {

  @Id private UUID id;

  @Column(name = "loan_application_id", nullable = false)
  private UUID loanApplicationId;

  @Column(nullable = false)
  private String status;

  @Column(name = "eligibility_reason", length = 2000)
  @Nullable
  private String eligibilityReason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "completed_at")
  @Nullable
  private Instant completedAt;

  @Column(name = "credit_score")
  @Nullable
  private Integer creditScore;

  @Column(name = "total_debt", precision = 19, scale = 2)
  @Nullable
  private BigDecimal totalDebt;

  @Column(name = "open_accounts")
  @Nullable
  private Integer openAccounts;

  @Column(name = "current_employer")
  @Nullable
  private String currentEmployer;

  @Column(name = "years_employed")
  @Nullable
  private Integer yearsEmployed;

  @Column(name = "annual_salary", precision = 19, scale = 2)
  @Nullable
  private BigDecimal annualSalary;

  @Column(name = "monthly_income", precision = 19, scale = 2)
  @Nullable
  private BigDecimal monthlyIncome;

  @Column(name = "monthly_expenses", precision = 19, scale = 2)
  @Nullable
  private BigDecimal monthlyExpenses;

  @Column(name = "assets", precision = 19, scale = 2)
  @Nullable
  private BigDecimal assets;

  @Column(name = "llm_eligible")
  @Nullable
  private Boolean llmEligible;

  @Column(name = "llm_reason", length = 2000)
  @Nullable
  private String llmReason;

  @SuppressWarnings("NullAway") // JPA requires a no-arg constructor; fields are set by the ORM
  protected AssessmentJpaEntity() {}

  /** Constructs a fully-populated entity for persistence. */
  AssessmentJpaEntity(
      UUID id,
      UUID loanApplicationId,
      String status,
      @Nullable String eligibilityReason,
      Instant createdAt,
      @Nullable Instant completedAt,
      @Nullable Integer creditScore,
      @Nullable BigDecimal totalDebt,
      @Nullable Integer openAccounts,
      @Nullable String currentEmployer,
      @Nullable Integer yearsEmployed,
      @Nullable BigDecimal annualSalary,
      @Nullable BigDecimal monthlyIncome,
      @Nullable BigDecimal monthlyExpenses,
      @Nullable BigDecimal assets,
      @Nullable Boolean llmEligible,
      @Nullable String llmReason) {
    this.id = id;
    this.loanApplicationId = loanApplicationId;
    this.status = status;
    this.eligibilityReason = eligibilityReason;
    this.createdAt = createdAt;
    this.completedAt = completedAt;
    this.creditScore = creditScore;
    this.totalDebt = totalDebt;
    this.openAccounts = openAccounts;
    this.currentEmployer = currentEmployer;
    this.yearsEmployed = yearsEmployed;
    this.annualSalary = annualSalary;
    this.monthlyIncome = monthlyIncome;
    this.monthlyExpenses = monthlyExpenses;
    this.assets = assets;
    this.llmEligible = llmEligible;
    this.llmReason = llmReason;
  }

  UUID getId() {
    return id;
  }

  UUID getLoanApplicationId() {
    return loanApplicationId;
  }

  String getStatus() {
    return status;
  }

  @Nullable
  String getEligibilityReason() {
    return eligibilityReason;
  }

  Instant getCreatedAt() {
    return createdAt;
  }

  @Nullable
  Instant getCompletedAt() {
    return completedAt;
  }

  @Nullable
  Integer getCreditScore() {
    return creditScore;
  }

  @Nullable
  BigDecimal getTotalDebt() {
    return totalDebt;
  }

  @Nullable
  Integer getOpenAccounts() {
    return openAccounts;
  }

  @Nullable
  String getCurrentEmployer() {
    return currentEmployer;
  }

  @Nullable
  Integer getYearsEmployed() {
    return yearsEmployed;
  }

  @Nullable
  BigDecimal getAnnualSalary() {
    return annualSalary;
  }

  @Nullable
  BigDecimal getMonthlyIncome() {
    return monthlyIncome;
  }

  @Nullable
  BigDecimal getMonthlyExpenses() {
    return monthlyExpenses;
  }

  @Nullable
  BigDecimal getAssets() {
    return assets;
  }

  @Nullable
  Boolean getLlmEligible() {
    return llmEligible;
  }

  @Nullable
  String getLlmReason() {
    return llmReason;
  }
}
