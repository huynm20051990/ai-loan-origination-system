package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.assessment.domain.model.AssessmentStatus;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/** JPA adapter implementing {@link AssessmentRepositoryPort}. */
@Repository
@ConditionalOnProperty(name = "spring.datasource.url")
class JpaAssessmentRepository implements AssessmentRepositoryPort {

  private final SpringDataAssessmentRepository repository;

  JpaAssessmentRepository(SpringDataAssessmentRepository repository) {
    this.repository = repository;
  }

  @Override
  public void save(Assessment assessment) {
    @Nullable CreditReport cr = assessment.creditReport();
    @Nullable EmploymentHistory eh = assessment.employmentHistory();
    @Nullable FinancialData fd = assessment.financialData();
    @Nullable LlmDecision ld = assessment.llmDecision();

    repository.save(
        new AssessmentJpaEntity(
            assessment.id(),
            assessment.loanApplicationId(),
            assessment.status().name(),
            assessment.eligibilityReason(),
            assessment.createdAt(),
            assessment.completedAt(),
            cr != null ? cr.creditScore() : null,
            cr != null ? cr.totalDebt() : null,
            cr != null ? cr.openAccounts() : null,
            eh != null ? eh.currentEmployer() : null,
            eh != null ? eh.yearsEmployed() : null,
            eh != null ? eh.annualSalary() : null,
            fd != null ? fd.monthlyIncome() : null,
            fd != null ? fd.monthlyExpenses() : null,
            fd != null ? fd.assets() : null,
            ld != null ? ld.eligible() : null,
            ld != null ? ld.reason() : null));
  }

  @Override
  public Optional<Assessment> findById(UUID assessmentId) {
    return repository.findById(assessmentId).map(this::toDomain);
  }

  @Override
  public Optional<Assessment> findByLoanApplicationId(UUID loanApplicationId) {
    return repository
        .findFirstByLoanApplicationIdOrderByCreatedAtDesc(loanApplicationId)
        .map(this::toDomain);
  }

  private Assessment toDomain(AssessmentJpaEntity e) {
    return new Assessment(
        e.getId(),
        e.getLoanApplicationId(),
        AssessmentStatus.valueOf(e.getStatus()),
        e.getEligibilityReason(),
        e.getCreatedAt(),
        e.getCompletedAt(),
        buildCreditReport(e),
        buildEmploymentHistory(e),
        buildFinancialData(e),
        buildLlmDecision(e));
  }

  @Nullable
  private CreditReport buildCreditReport(AssessmentJpaEntity e) {
    Integer creditScore = e.getCreditScore();
    if (creditScore == null) {
      return null;
    }
    return new CreditReport(
        creditScore,
        Objects.requireNonNull(e.getTotalDebt()),
        Objects.requireNonNull(e.getOpenAccounts()));
  }

  @Nullable
  private EmploymentHistory buildEmploymentHistory(AssessmentJpaEntity e) {
    String currentEmployer = e.getCurrentEmployer();
    if (currentEmployer == null) {
      return null;
    }
    return new EmploymentHistory(
        currentEmployer,
        Objects.requireNonNull(e.getYearsEmployed()),
        Objects.requireNonNull(e.getAnnualSalary()));
  }

  @Nullable
  private FinancialData buildFinancialData(AssessmentJpaEntity e) {
    BigDecimal monthlyIncome = e.getMonthlyIncome();
    if (monthlyIncome == null) {
      return null;
    }
    return new FinancialData(
        monthlyIncome,
        Objects.requireNonNull(e.getMonthlyExpenses()),
        Objects.requireNonNull(e.getAssets()));
  }

  @Nullable
  private LlmDecision buildLlmDecision(AssessmentJpaEntity e) {
    Boolean llmEligible = e.getLlmEligible();
    if (llmEligible == null) {
      return null;
    }
    return new LlmDecision(llmEligible, Objects.requireNonNull(e.getLlmReason()));
  }
}
