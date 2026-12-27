package com.ai.loan.origination.system.assessment.infrastructure.input.rest;

import com.ai.loan.origination.system.api.core.assessment.dto.AssessmentResponse;
import com.ai.loan.origination.system.api.core.assessment.dto.CreditReportData;
import com.ai.loan.origination.system.api.core.assessment.dto.EmploymentHistoryData;
import com.ai.loan.origination.system.api.core.assessment.dto.FinancialData;
import com.ai.loan.origination.system.api.core.assessment.dto.LlmDecisionData;
import com.ai.loan.origination.system.api.core.assessment.dto.StartAssessmentRequest;
import com.ai.loan.origination.system.api.core.assessment.v1.AssessmentAPI;
import com.ai.loan.origination.system.assessment.application.port.input.FindAssessmentByApplicationUseCase;
import com.ai.loan.origination.system.assessment.application.port.input.GetAssessmentUseCase;
import com.ai.loan.origination.system.assessment.application.port.input.StartAssessmentCommand;
import com.ai.loan.origination.system.assessment.application.port.input.StartAssessmentUseCase;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import jakarta.annotation.Nullable;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.RestController;

/** REST controller for assessment operations. */
@RestController
public class AssessmentController implements AssessmentAPI {

  private final StartAssessmentUseCase startAssessmentUseCase;
  private final GetAssessmentUseCase getAssessmentUseCase;
  private final FindAssessmentByApplicationUseCase findAssessmentByApplicationUseCase;

  /** Creates the controller with its required use cases. */
  public AssessmentController(
      StartAssessmentUseCase startAssessmentUseCase,
      GetAssessmentUseCase getAssessmentUseCase,
      FindAssessmentByApplicationUseCase findAssessmentByApplicationUseCase) {
    this.startAssessmentUseCase = startAssessmentUseCase;
    this.getAssessmentUseCase = getAssessmentUseCase;
    this.findAssessmentByApplicationUseCase = findAssessmentByApplicationUseCase;
  }

  @Override
  public AssessmentResponse startAssessment(StartAssessmentRequest request) {
    String callerId = extractCallerId();
    Assessment assessment =
        startAssessmentUseCase.startAssessment(
            new StartAssessmentCommand(request.loanApplicationId(), callerId));
    return toResponse(assessment);
  }

  @Override
  public AssessmentResponse getAssessment(UUID assessmentId) {
    Assessment assessment = getAssessmentUseCase.getAssessment(assessmentId);
    return toResponse(assessment);
  }

  @Override
  public AssessmentResponse getAssessmentByApplication(UUID loanApplicationId) {
    Assessment assessment =
        findAssessmentByApplicationUseCase.findByLoanApplicationId(loanApplicationId);
    return toResponse(assessment);
  }

  private AssessmentResponse toResponse(Assessment assessment) {
    return new AssessmentResponse(
        assessment.id(),
        assessment.loanApplicationId(),
        assessment.status().name(),
        assessment.eligibilityReason(),
        assessment.createdAt(),
        assessment.completedAt(),
        toCreditReportData(assessment),
        toEmploymentHistoryData(assessment),
        toFinancialData(assessment),
        toLlmDecisionData(assessment.llmDecision()));
  }

  @Nullable
  private CreditReportData toCreditReportData(Assessment assessment) {
    var cr = assessment.creditReport();
    if (cr == null) {
      return null;
    }
    return new CreditReportData(cr.creditScore(), cr.totalDebt(), cr.openAccounts());
  }

  @Nullable
  private EmploymentHistoryData toEmploymentHistoryData(Assessment assessment) {
    var eh = assessment.employmentHistory();
    if (eh == null) {
      return null;
    }
    return new EmploymentHistoryData(eh.currentEmployer(), eh.yearsEmployed(), eh.annualSalary());
  }

  @Nullable
  private FinancialData toFinancialData(Assessment assessment) {
    var fd = assessment.financialData();
    if (fd == null) {
      return null;
    }
    return new FinancialData(fd.monthlyIncome(), fd.monthlyExpenses(), fd.assets());
  }

  @Nullable
  private LlmDecisionData toLlmDecisionData(@Nullable LlmDecision llmDecision) {
    if (llmDecision == null) {
      return null;
    }
    return new LlmDecisionData(llmDecision.eligible(), llmDecision.reason());
  }

  private String extractCallerId() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
      throw new ForbiddenException("No authenticated user");
    }
    String subject = jwtAuth.getToken().getSubject();
    return Objects.requireNonNullElseGet(
        subject,
        () -> {
          throw new ForbiddenException("JWT has no subject claim");
        });
  }
}
