package com.ai.loan.origination.system.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ai.loan.origination.system.assessment.application.port.input.StartAssessmentCommand;
import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LoanApplicationGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import com.ai.loan.origination.system.assessment.application.service.StartAssessmentService;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Service-level tests for the Start Assessment use case. */
@ExtendWith(MockitoExtension.class)
@DisplayName("StartAssessmentService")
class StartAssessmentServiceTest {

  private static final String OWNER_ID = "owner-user-id";
  private static final String FULL_NAME = "Jane Doe";
  private static final String DATE_OF_BIRTH = "1990-05-15";
  private static final String SSN = "000-00-0000";

  @Mock private LoanApplicationGatewayPort gatewayPort;
  @Mock private IdentityCheckGatewayPort identityCheckPort;
  @Mock private AssessmentRepositoryPort assessmentRepository;
  @Mock private CreditReportGatewayPort creditReportPort;
  @Mock private EmploymentHistoryGatewayPort employmentHistoryPort;
  @Mock private FinancialDataGatewayPort financialDataPort;
  @Mock private PolicyStoreGatewayPort policyStorePort;
  @Mock private LlmGatewayPort llmGatewayPort;

  @ParameterizedTest(name = "The one where the application is {0} — service proceeds")
  @EnumSource(
      value = LoanApplicationStatus.class,
      names = {"SUBMITTED", "ASSESSING"})
  @DisplayName("Allowed statuses — service proceeds without exception")
  void proceedsForAllowedStatuses(LoanApplicationStatus allowedStatus) {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, allowedStatus, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "ok"));

    assertThatCode(() -> newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID)))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName(
      "The one where the application is PENDING_APPROVAL"
          + " — service throws InvalidStateTransitionException")
  void rejectsWhenApplicationIsPendingApproval() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.PENDING_APPROVAL, OWNER_ID));

    assertThatThrownBy(
            () -> newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID)))
        .isInstanceOf(InvalidStateTransitionException.class);
  }

  @Test
  @DisplayName("The one where the caller is not the owner — service throws ForbiddenException")
  void rejectsWhenCallerIsNotOwner() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));

    assertThatThrownBy(
            () ->
                newService()
                    .startAssessment(new StartAssessmentCommand(appId, "different-user-id")))
        .isInstanceOf(ForbiddenException.class);
  }

  @Test
  @DisplayName(
      "The one where startAssessment is called"
          + " — returns an Assessment record in ASSESSING status")
  void returnsAssessmentInAssessingStatus() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "ok"));

    Assessment result = newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    assertThat(result.id()).isNotNull();
    assertThat(result.loanApplicationId()).isEqualTo(appId);
    assertThat(result.status()).isEqualTo(AssessmentStatus.ASSESSING);
    assertThat(result.completedAt()).isNull();
  }

  @Test
  @DisplayName(
      "The one where identity verification fails"
          + " — INELIGIBLE assessment with reason and completedAt is saved to the repository")
  void identityCheckFailureSavesIneligibleAssessment() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(false);

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(
            argThat(
                a ->
                    a.status() == AssessmentStatus.INELIGIBLE
                        && "Identity verification failed".equals(a.eligibilityReason())
                        && a.completedAt() != null));
  }

  @Test
  @DisplayName("The one where startAssessment completes — assessment is saved to the repository")
  void assessmentIsSavedToRepository() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "ok"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository, times(2)).save(any());
  }

  @Test
  @DisplayName(
      "The one where identity passes"
          + " — credit report, employment history, and financial data are saved in the assessment")
  void dataGatheredWhenIdentityPasses() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(740, new BigDecimal("45000.00"), 3));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Acme Corp", 5, new BigDecimal("95000.00")));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(
            new FinancialData(
                new BigDecimal("7916.67"), new BigDecimal("3200.00"), new BigDecimal("120000.00")));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "ok"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(
            argThat(
                a ->
                    a.creditReport() != null
                        && a.creditReport().creditScore() == 740
                        && a.creditReport().totalDebt().compareTo(new BigDecimal("45000.00")) == 0
                        && a.employmentHistory() != null
                        && "Acme Corp".equals(a.employmentHistory().currentEmployer())
                        && a.financialData() != null
                        && a.financialData().monthlyIncome().compareTo(new BigDecimal("7916.67"))
                            == 0));
  }

  @Test
  @DisplayName(
      "The one where LLM returns a decision"
          + " — the saved assessment carries the LlmDecision result")
  void assessmentCarriesLlmDecisionFromGateway() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "All criteria met"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(
            argThat(
                a ->
                    a.llmDecision() != null
                        && a.llmDecision().eligible()
                        && "All criteria met".equals(a.llmDecision().reason())));
  }

  @Test
  @DisplayName(
      "The one where all data is gathered and policies are retrieved"
          + " — LLM gateway is called with the gathered data and policies")
  void llmGatewayIsCalledWithGatheredDataAndPolicies() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    CreditReport creditReport = new CreditReport(700, BigDecimal.ZERO, 0);
    EmploymentHistory employmentHistory = new EmploymentHistory("Employer", 0, BigDecimal.ZERO);
    FinancialData financialData =
        new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    List<String> policies = List.of("Max DTI: 43%");
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(creditReport);
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(employmentHistory);
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(financialData);
    given(policyStorePort.getPolicies()).willReturn(policies);
    given(llmGatewayPort.assess(creditReport, employmentHistory, financialData, policies))
        .willReturn(new LlmDecision(true, "All criteria met"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(llmGatewayPort).assess(creditReport, employmentHistory, financialData, policies);
  }

  @Test
  @DisplayName(
      "The one where identity passes and all data is gathered"
          + " — policy store is queried after data gathering")
  void policyStoreIsQueriedAfterDataGathering() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Max DTI: 43%"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "ok"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(policyStorePort).getPolicies();
  }

  @Test
  @DisplayName(
      "The one where the Credit Report API throws a RuntimeException"
          + " — FAILED assessment is saved and loan application is left in ASSESSING status")
  void creditReportApiFailureSavesFailedAssessmentAndLeavesAppInAssessing() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willThrow(new RuntimeException("Credit Report API timeout"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(argThat(a -> a.status() == AssessmentStatus.FAILED && a.completedAt() != null));
    verify(gatewayPort, times(1))
        .transitionApplicationStatus(appId, LoanApplicationStatus.ASSESSING, null);
    verify(gatewayPort, times(0))
        .transitionApplicationStatus(any(), eq(LoanApplicationStatus.PENDING_APPROVAL), any());
    verify(gatewayPort, times(0))
        .transitionApplicationStatus(any(), eq(LoanApplicationStatus.INELIGIBLE), any());
  }

  @Test
  @DisplayName(
      "The one where the LLM throws a RuntimeException"
          + " — FAILED assessment with completedAt is saved, service returns initial ASSESSING record")
  void llmExceptionProducesFailedAssessment() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willThrow(new IllegalStateException("LLM parse failure"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(
            argThat(
                a ->
                    a.status() == AssessmentStatus.FAILED
                        && a.llmDecision() == null
                        && a.completedAt() != null));
  }

  @Test
  @DisplayName(
      "The one where the LLM decision reason contains a raw SSN"
          + " — the SSN is redacted in the saved assessment's eligibilityReason and llmDecision")
  void ssnInLlmReasonIsRedactedBeforePersisting() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(
            new LlmDecision(
                false, "Application denied. SSN 123-45-6789 found in derogatory records."));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(assessmentRepository)
        .save(
            argThat(
                a ->
                    a.status() == AssessmentStatus.INELIGIBLE
                        && a.eligibilityReason() != null
                        && !a.eligibilityReason().contains("123-45-6789")
                        && a.llmDecision() != null
                        && !a.llmDecision().reason().contains("123-45-6789")));
  }

  @Test
  @DisplayName(
      "The one where the LLM returns eligible"
          + " — saves ELIGIBLE assessment and transitions loan application to PENDING_APPROVAL")
  void eligibleDecisionSavesEligibleAssessmentAndTransitionsToPendingApproval() {
    UUID appId = UUID.randomUUID();
    given(gatewayPort.getLoanApplication(appId))
        .willReturn(loanApp(appId, LoanApplicationStatus.SUBMITTED, OWNER_ID));
    given(identityCheckPort.checkIdentity(any(LoanApplicationData.class))).willReturn(true);
    given(creditReportPort.getCreditReport(any(LoanApplicationData.class)))
        .willReturn(new CreditReport(700, BigDecimal.ZERO, 0));
    given(employmentHistoryPort.getEmploymentHistory(any(LoanApplicationData.class)))
        .willReturn(new EmploymentHistory("Employer", 0, BigDecimal.ZERO));
    given(financialDataPort.getFinancialData(any(LoanApplicationData.class)))
        .willReturn(new FinancialData(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    given(policyStorePort.getPolicies()).willReturn(List.of("Policy"));
    given(llmGatewayPort.assess(any(), any(), any(), any()))
        .willReturn(new LlmDecision(true, "All criteria met"));

    newService().startAssessment(new StartAssessmentCommand(appId, OWNER_ID));

    verify(gatewayPort)
        .transitionApplicationStatus(appId, LoanApplicationStatus.PENDING_APPROVAL, null);
    verify(assessmentRepository)
        .save(argThat(a -> a.status() == AssessmentStatus.ELIGIBLE && a.completedAt() != null));
  }

  private LoanApplicationData loanApp(UUID appId, LoanApplicationStatus status, String borrowerId) {
    return new LoanApplicationData(status, borrowerId, FULL_NAME, DATE_OF_BIRTH, SSN);
  }

  private StartAssessmentService newService() {
    return new StartAssessmentService(
        gatewayPort,
        identityCheckPort,
        assessmentRepository,
        creditReportPort,
        employmentHistoryPort,
        financialDataPort,
        policyStorePort,
        llmGatewayPort);
  }
}
