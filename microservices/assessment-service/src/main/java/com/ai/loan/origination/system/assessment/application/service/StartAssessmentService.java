package com.ai.loan.origination.system.assessment.application.service;

import com.ai.loan.origination.system.assessment.application.port.input.StartAssessmentCommand;
import com.ai.loan.origination.system.assessment.application.port.input.StartAssessmentUseCase;
import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LoanApplicationGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.assessment.domain.model.AssessmentStatus;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Orchestrates the automated underwriting workflow for a loan application. */
@Service
public class StartAssessmentService implements StartAssessmentUseCase {

  private static final Logger log = LoggerFactory.getLogger(StartAssessmentService.class);

  private final LoanApplicationGatewayPort loanApplicationGateway;
  private final IdentityCheckGatewayPort identityCheckGateway;
  private final AssessmentRepositoryPort assessmentRepository;
  private final CreditReportGatewayPort creditReportGateway;
  private final EmploymentHistoryGatewayPort employmentHistoryGateway;
  private final FinancialDataGatewayPort financialDataGateway;
  private final PolicyStoreGatewayPort policyStoreGateway;
  private final LlmGatewayPort llmGateway;

  /** Creates a new service with the required output ports. */
  public StartAssessmentService(
      LoanApplicationGatewayPort loanApplicationGateway,
      IdentityCheckGatewayPort identityCheckGateway,
      AssessmentRepositoryPort assessmentRepository,
      CreditReportGatewayPort creditReportGateway,
      EmploymentHistoryGatewayPort employmentHistoryGateway,
      FinancialDataGatewayPort financialDataGateway,
      PolicyStoreGatewayPort policyStoreGateway,
      LlmGatewayPort llmGateway) {
    this.loanApplicationGateway = loanApplicationGateway;
    this.identityCheckGateway = identityCheckGateway;
    this.assessmentRepository = assessmentRepository;
    this.creditReportGateway = creditReportGateway;
    this.employmentHistoryGateway = employmentHistoryGateway;
    this.financialDataGateway = financialDataGateway;
    this.policyStoreGateway = policyStoreGateway;
    this.llmGateway = llmGateway;
  }

  /**
   * Runs the automated underwriting workflow synchronously and returns the initial ASSESSING
   * snapshot. The final outcome (ELIGIBLE, INELIGIBLE, or FAILED) is persisted under the same ID
   * and can be observed via the GET endpoint.
   */
  @Override
  public Assessment startAssessment(StartAssessmentCommand command) {
    LoanApplicationData loanApp =
        loanApplicationGateway.getLoanApplication(command.loanApplicationId());

    if (loanApp.status() != LoanApplicationStatus.SUBMITTED
        && loanApp.status() != LoanApplicationStatus.ASSESSING) {
      throw new InvalidStateTransitionException(
          "Assessment cannot be started: loan application is in " + loanApp.status() + " status");
    }

    if (!loanApp.borrowerId().equals(command.callerId())) {
      throw new ForbiddenException(
          "Access denied to loan application " + command.loanApplicationId());
    }

    UUID assessmentId = UUID.randomUUID();
    Instant createdAt = Instant.now();
    Assessment initial =
        new Assessment(
            assessmentId,
            command.loanApplicationId(),
            AssessmentStatus.ASSESSING,
            null,
            createdAt,
            null,
            null,
            null,
            null,
            null);
    assessmentRepository.save(initial);

    if (loanApp.status() == LoanApplicationStatus.SUBMITTED) {
      loanApplicationGateway.transitionApplicationStatus(
          command.loanApplicationId(), LoanApplicationStatus.ASSESSING, null);
    }

    if (!identityCheckGateway.checkIdentity(loanApp)) {
      Assessment ineligible =
          new Assessment(
              assessmentId,
              command.loanApplicationId(),
              AssessmentStatus.INELIGIBLE,
              "Identity verification failed",
              createdAt,
              Instant.now(),
              null,
              null,
              null,
              null);
      assessmentRepository.save(ineligible);
      return initial;
    }

    CreditReport creditReport;
    EmploymentHistory employmentHistory;
    FinancialData financialData;
    List<String> policies;
    try {
      creditReport = creditReportGateway.getCreditReport(loanApp);
      employmentHistory = employmentHistoryGateway.getEmploymentHistory(loanApp);
      financialData = financialDataGateway.getFinancialData(loanApp);
      policies = policyStoreGateway.getPolicies();
    } catch (RuntimeException e) {
      log.error("Data gathering failed for loanApplicationId={}", command.loanApplicationId(), e);
      assessmentRepository.save(
          new Assessment(
              assessmentId,
              command.loanApplicationId(),
              AssessmentStatus.FAILED,
              null,
              createdAt,
              Instant.now(),
              null,
              null,
              null,
              null));
      return initial;
    }

    LlmDecision llmDecision;
    try {
      LlmDecision raw = llmGateway.assess(creditReport, employmentHistory, financialData, policies);
      llmDecision = new LlmDecision(raw.eligible(), sanitizeSsn(raw.reason()));
    } catch (RuntimeException e) {
      log.error("LLM assessment failed for loanApplicationId={}", command.loanApplicationId(), e);
      Assessment failed =
          new Assessment(
              assessmentId,
              command.loanApplicationId(),
              AssessmentStatus.FAILED,
              null,
              createdAt,
              Instant.now(),
              creditReport,
              employmentHistory,
              financialData,
              null);
      assessmentRepository.save(failed);
      return initial;
    }

    if (llmDecision.eligible()) {
      loanApplicationGateway.transitionApplicationStatus(
          command.loanApplicationId(), LoanApplicationStatus.PENDING_APPROVAL, null);
      Assessment eligible =
          new Assessment(
              assessmentId,
              command.loanApplicationId(),
              AssessmentStatus.ELIGIBLE,
              null,
              createdAt,
              Instant.now(),
              creditReport,
              employmentHistory,
              financialData,
              llmDecision);
      assessmentRepository.save(eligible);
    } else {
      loanApplicationGateway.transitionApplicationStatus(
          command.loanApplicationId(), LoanApplicationStatus.INELIGIBLE, llmDecision.reason());
      Assessment ineligible =
          new Assessment(
              assessmentId,
              command.loanApplicationId(),
              AssessmentStatus.INELIGIBLE,
              llmDecision.reason(),
              createdAt,
              Instant.now(),
              creditReport,
              employmentHistory,
              financialData,
              llmDecision);
      assessmentRepository.save(ineligible);
    }

    return initial;
  }

  private String sanitizeSsn(String text) {
    return text.replaceAll("\\d{3}-\\d{2}-\\d{4}", "[REDACTED]");
  }
}
