package com.ai.loan.origination.system.assessment.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests verifying that assessment data is persisted to the PostgreSQL database. */
@DisplayName("Assessment database persistence")
class DatabasePersistenceAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;
  @Autowired private TestPolicyStoreConfig testPolicyStoreConfig;
  @Autowired private TestLlmGatewayConfig testLlmGatewayConfig;
  @Autowired private TestLoanApplicationGatewayConfig testLoanApplicationGatewayConfig;

  @BeforeEach
  void resetTestStubs() {
    testPolicyStoreConfig.callCount.set(0);
    testLlmGatewayConfig.simulateParseFailure.set(false);
    testLlmGatewayConfig.simulateIneligibleDecision.set(false);
    testLlmGatewayConfig.simulateSsnInReason.set(false);
    testLoanApplicationGatewayConfig.recordedTransitions.clear();
  }

  @Nested
  @DisplayName("Must not persist the borrower's SSN in assessment-service")
  class MustNotPersistBorrowerSsn {

    private static final String SSN = "123-45-6789";

    @Test
    @DisplayName(
        "The one where the LLM decision reason contains a raw SSN"
            + " — the SSN is not present in the persisted assessment record")
    void ssnInLlmReasonIsNotPersistedInAssessment() throws Exception {
      testLlmGatewayConfig.simulateSsnInReason.set(true);

      MvcTestResult postResult =
          mvc.post()
              .uri("/api/v1/assessments")
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "loanApplicationId": "%s" }
                  """
                      .formatted(TestLoanApplicationGatewayConfig.SUBMITTED_APP_SSN_LEAK))
              .exchange();

      assertThat(postResult).hasStatus(HttpStatus.ACCEPTED);
      String assessmentId =
          com.jayway.jsonpath.JsonPath.read(
              new String(
                  postResult.getMvcResult().getResponse().getContentAsByteArray(),
                  StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.eligibilityReason")
          .asString()
          .doesNotContain(SSN);
      assertThat(getResult)
          .bodyJson()
          .extractingPath("$.llmDecision.reason")
          .asString()
          .doesNotContain(SSN);
    }
  }

  @Nested
  @DisplayName(
      "Must persist all gathered third-party data and the LLM result to"
          + " assessment-service's database")
  class MustPersistAllDataToDatabase {

    @Test
    @DisplayName(
        "The one where the full workflow completes with an eligible decision"
            + " — credit report, employment history, financial data, and LLM decision are all"
            + " retrievable via GET after the workflow persists them to the database")
    void allGatheredDataAndLlmDecisionArePersisted() throws Exception {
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
                  StandardCharsets.UTF_8),
              "$.id");

      MvcTestResult getResult =
          mvc.get()
              .uri("/api/v1/assessments/" + assessmentId)
              .with(jwt().jwt(j -> j.subject(TestLoanApplicationGatewayConfig.BORROWER_A_ID)))
              .exchange();

      assertThat(getResult).hasStatus(HttpStatus.OK);
      assertThat(getResult).bodyJson().extractingPath("$.status").asString().isEqualTo("ELIGIBLE");
      assertThat(getResult).bodyJson().extractingPath("$.completedAt").asString().isNotBlank();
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
  }
}
