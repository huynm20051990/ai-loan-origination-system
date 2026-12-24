package com.ai.loan.origination.system.assessment.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the Start Assessment feature. */
@DisplayName("Start Assessment")
class StartAssessmentAcceptanceIT extends AcceptanceTest {

  @Autowired private MockMvcTester mvc;
  @Autowired private TestPolicyStoreConfig testPolicyStoreConfig;
  @Autowired private TestLlmGatewayConfig testLlmGatewayConfig;
  @Autowired private TestLoanApplicationGatewayConfig testLoanApplicationGatewayConfig;
  @Autowired private TestCreditReportGatewayConfig testCreditReportGatewayConfig;

  @BeforeEach
  void resetTestStubs() {
    testPolicyStoreConfig.callCount.set(0);
    testLlmGatewayConfig.simulateParseFailure.set(false);
    testLlmGatewayConfig.simulateIneligibleDecision.set(false);
    testCreditReportGatewayConfig.simulateFailure.set(false);
    testLoanApplicationGatewayConfig.recordedTransitions.clear();
  }

  @Nested
  @DisplayName(
      "Must only accept assessment requests for applications in SUBMITTED or ASSESSING status")
  class OnlySubmittedOrAssessingStatusIsAccepted {

    @ParameterizedTest(name = "{0}")
    @MethodSource(
        "com.ai.loan.origination.system.assessment.acceptance"
            + ".StartAssessmentAcceptanceIT#statusCases")
    void assessmentRequestByApplicationStatus(
        String description, String loanApplicationId, HttpStatus expectedStatus) {

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(
                  jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.DEFAULT_TEST_BORROWER)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(loanApplicationId))
              .exchange();

      assertThat(result).hasStatus(expectedStatus);
    }
  }

  @Nested
  @DisplayName("Must only allow the borrower who owns the application to trigger assessment")
  class OnlyOwnerCanTriggerAssessment {

    @Test
    @DisplayName("The one where the borrower owns the application — workflow begins, 202 accepted")
    void ownerCanTriggerAssessment() {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(
                          TestLoanApplicationGatewayConfig.SUBMITTED_APP_OWNED_BY_BORROWER_A))
              .exchange();

      assertThat(result).hasStatus(HttpStatus.ACCEPTED);
    }

    @Test
    @DisplayName("The one where the borrower does not own the application — 403 Forbidden")
    void nonOwnerIsRejected() {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject("borrower-b-user-id")))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(
                          TestLoanApplicationGatewayConfig.SUBMITTED_APP_OWNED_BY_BORROWER_A))
              .exchange();

      assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
    }
  }

  @Nested
  @DisplayName("Must transition the application to ASSESSING before gathering data")
  class MustTransitionToAssessingBeforeGatheringData {

    @Test
    @DisplayName(
        "The one where a SUBMITTED application is assessed"
            + " — returns 202 with an assessment record in ASSESSING status")
    void submittedApplicationReturns202WithAssessingStatusBody() {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(
                          TestLoanApplicationGatewayConfig.SUBMITTED_APP_OWNED_BY_BORROWER_A))
              .exchange();

      assertThat(result).hasStatus(HttpStatus.ACCEPTED);
      assertThat(result).bodyJson().extractingPath("$.id").asString().isNotBlank();
      assertThat(result)
          .bodyJson()
          .extractingPath("$.loanApplicationId")
          .asString()
          .isEqualTo(TestLoanApplicationGatewayConfig.SUBMITTED_APP_OWNED_BY_BORROWER_A.toString());
      assertThat(result).bodyJson().extractingPath("$.status").asString().isEqualTo("ASSESSING");
      assertThat(result).bodyJson().extractingPath("$.completedAt").isNull();
    }
  }

  @Nested
  @DisplayName(
      "Must verify applicant identity first and immediately mark INELIGIBLE if identity check fails")
  class MustVerifyIdentityFirstAndMarkIneligibleIfFails {

    @Test
    @DisplayName(
        "The one where identity verification fails"
            + " — assessment becomes INELIGIBLE with reason and completedAt set")
    void identityCheckFailureMarksAssessmentIneligible() {
      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_IDENTITY_FAILS))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(postResult.getMvcResult().getResponse().getContentAsByteArray()), "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.status")
          .asString()
          .isEqualTo("INELIGIBLE");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.eligibilityReason")
          .asString()
          .isEqualTo("Identity verification failed");
      assertThat(getResult).bodyJson().extractingPath("$.completedAt").asString().isNotBlank();
    }
  }

  @Nested
  @DisplayName("Must gather credit, employment, and financial data after identity passes")
  class MustGatherDataAfterIdentityPasses {

    @Test
    @DisplayName(
        "The one where identity passes"
            + " — credit report, employment history, and financial data are present in the"
            + " completed assessment")
    void dataGatheredWhenIdentityPasses() {
      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_DATA_GATHERING))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(postResult.getMvcResult().getResponse().getContentAsByteArray()), "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.creditReport.creditScore")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.INTEGER)
          .isEqualTo(740);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.creditReport.totalDebt")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("45000.00");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.creditReport.openAccounts")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.INTEGER)
          .isEqualTo(3);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.employmentHistory.currentEmployer")
          .asString()
          .isEqualTo("Acme Corp");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.employmentHistory.yearsEmployed")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.INTEGER)
          .isEqualTo(5);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.employmentHistory.annualSalary")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("95000.00");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.financialData.monthlyIncome")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("7916.67");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.financialData.monthlyExpenses")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("3200.00");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.financialData.assets")
          .convertTo(org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("120000.00");
    }
  }

  @Nested
  @DisplayName(
      "Must query lending policies from the internal policy store"
          + " after all third-party data is collected")
  class MustQueryLendingPoliciesAfterDataGathering {

    @Test
    @DisplayName(
        "The one where applicable lending policies are retrieved successfully"
            + " after credit, employment, and financial data are gathered")
    void policiesQueriedAfterDataGathering() {
      mvc.post()
          .uri("/api/v1/assessments")
          .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
          .contentType(MediaType.APPLICATION_JSON)
          .content(
              """
              { "loanApplicationId": "%s" }
              """
                  .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_POLICY_LOOKUP))
          .exchange();

      assertThat(testPolicyStoreConfig.callCount.get())
          .as("Policy store must be queried once per assessment workflow")
          .isEqualTo(1);
    }
  }

  @Nested
  @DisplayName(
      "Must send a structured prompt to the LLM containing applicant data and policies"
          + " and receive a structured decision")
  class MustSendStructuredPromptToLlm {

    @Test
    @DisplayName(
        "The one where the LLM returns { \"eligible\": true, \"reason\": \"All criteria met\" }"
            + " and the response is parsed successfully")
    void llmReturnsEligibleDecisionAndResponseIsParsed() throws Exception {
      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_DATA_GATHERING))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(
                  postResult.getMvcResult().getResponse().getContentAsByteArray(),
                  java.nio.charset.StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.llmDecision.eligible")
          .asBoolean()
          .isTrue();
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.llmDecision.reason")
          .asString()
          .isEqualTo("All criteria met");
    }

    @Test
    @DisplayName(
        "The one where the LLM returns invalid JSON"
            + " — workflow halts, assessment is FAILED, llmDecision is null")
    void llmInvalidJsonHaltsWorkflowWithFailedStatus() throws Exception {
      testLlmGatewayConfig.simulateParseFailure.set(true);

      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_FAILS))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(
                  postResult.getMvcResult().getResponse().getContentAsByteArray(),
                  java.nio.charset.StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult).bodyJson().extractingPath("$.status").asString().isEqualTo("FAILED");
      assertThat(getResult).bodyJson().extractingPath("$.llmDecision").isNull();
    }
  }

  @Nested
  @DisplayName("Must transition to PENDING_APPROVAL when the LLM returns eligible")
  class MustTransitionToPendingApprovalWhenLlmReturnsEligible {

    @Test
    @DisplayName(
        "The one where the LLM returns eligible"
            + " — assessment status is ELIGIBLE, completedAt is set,"
            + " and the loan application is transitioned to PENDING_APPROVAL")
    void eligibleLlmDecisionTransitionsAssessmentToEligible() throws Exception {
      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_ELIGIBLE))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(
                  postResult.getMvcResult().getResponse().getContentAsByteArray(),
                  java.nio.charset.StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult).bodyJson().extractingPath("$.status").asString().isEqualTo("ELIGIBLE");
      assertThat(getResult).bodyJson().extractingPath("$.completedAt").asString().isNotBlank();
      assertThat(testLoanApplicationGatewayConfig.recordedTransitions)
          .containsEntry(
              TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_ELIGIBLE,
              com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus
                  .PENDING_APPROVAL);
    }
  }

  @Nested
  @DisplayName(
      "Must transition to INELIGIBLE with the LLM-provided reason when the LLM returns ineligible")
  class MustTransitionToIneligibleWhenLlmReturnsIneligible {

    @Test
    @DisplayName(
        "The one where the LLM returns ineligible"
            + " — assessment is INELIGIBLE with the LLM reason,"
            + " loan application transitions to INELIGIBLE")
    void ineligibleLlmDecisionTransitionsAssessmentToIneligible() throws Exception {
      testLlmGatewayConfig.simulateIneligibleDecision.set(true);

      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_INELIGIBLE))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(
                  postResult.getMvcResult().getResponse().getContentAsByteArray(),
                  java.nio.charset.StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.status")
          .asString()
          .isEqualTo("INELIGIBLE");
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.eligibilityReason")
          .asString()
          .isEqualTo("Debt-to-income ratio exceeds 43% policy limit");
      assertThat(getResult).bodyJson().extractingPath("$.completedAt").asString().isNotBlank();
      assertThat(testLoanApplicationGatewayConfig.recordedTransitions)
          .containsEntry(
              TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_INELIGIBLE,
              com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus
                  .INELIGIBLE);
    }
  }

  @Nested
  @DisplayName(
      "Must halt the workflow and leave the application in ASSESSING status"
          + " if any third-party API call fails or the LLM response is unparseable")
  class MustHaltWorkflowAndLeaveApplicationInAssessingStatus {

    @Test
    @DisplayName(
        "The one where the Credit Report API times out"
            + " — workflow stops and loan application is left in ASSESSING status")
    void creditReportApiFailureHaltsWorkflowInAssessingStatus() throws Exception {
      testCreditReportGatewayConfig.simulateFailure.set(true);

      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(
                          TestLoanApplicationGatewayConfig.SUBMITTED_APP_CREDIT_REPORT_FAILS))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      assertThat(testLoanApplicationGatewayConfig.recordedTransitions)
          .as(
              "Loan application must be transitioned to ASSESSING and left there when a third-party API fails")
          .containsEntry(
              TestLoanApplicationGatewayConfig.SUBMITTED_APP_CREDIT_REPORT_FAILS,
              com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus
                  .ASSESSING);
    }

    @Test
    @DisplayName(
        "The one where the LLM returns a malformed response"
            + " — workflow stops and loan application is left in ASSESSING status")
    void llmMalformedResponseHaltsWorkflowInAssessingStatus() throws Exception {
      testLlmGatewayConfig.simulateParseFailure.set(true);

      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_FAILS))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      assertThat(testLoanApplicationGatewayConfig.recordedTransitions)
          .as(
              "Loan application must be transitioned to ASSESSING and left there when the LLM response is unparseable")
          .containsEntry(
              TestLoanApplicationGatewayConfig.SUBMITTED_APP_LLM_FAILS,
              com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus
                  .ASSESSING);
    }
  }

  // ---------------------------------------------------------------------------
  // Test data — one row per cell in the spec's status table
  // UUIDs are fixed sentinels; the stub LoanApplicationGatewayPort (once
  // created) will map each one to its named status.
  // ---------------------------------------------------------------------------

  static Stream<Arguments> statusCases() {
    return Stream.of(
        Arguments.of(
            "The one where the application is SUBMITTED — workflow begins, 202 accepted",
            "aaaaaaaa-0000-0000-0000-000000000001",
            HttpStatus.ACCEPTED),
        Arguments.of(
            "The one where the application is ASSESSING — retry allowed, 202 accepted",
            "aaaaaaaa-0000-0000-0000-000000000002",
            HttpStatus.ACCEPTED),
        Arguments.of(
            "The one where the application is PENDING_APPROVAL — rejected with 422",
            "aaaaaaaa-0000-0000-0000-000000000003",
            HttpStatus.UNPROCESSABLE_ENTITY),
        Arguments.of(
            "The one where the application is INELIGIBLE — rejected with 422",
            "aaaaaaaa-0000-0000-0000-000000000004",
            HttpStatus.UNPROCESSABLE_ENTITY),
        Arguments.of(
            "The one where the application is APPROVED — rejected with 422",
            "aaaaaaaa-0000-0000-0000-000000000005",
            HttpStatus.UNPROCESSABLE_ENTITY),
        Arguments.of(
            "The one where the application is DENIED — rejected with 422",
            "aaaaaaaa-0000-0000-0000-000000000006",
            HttpStatus.UNPROCESSABLE_ENTITY));
  }
}
