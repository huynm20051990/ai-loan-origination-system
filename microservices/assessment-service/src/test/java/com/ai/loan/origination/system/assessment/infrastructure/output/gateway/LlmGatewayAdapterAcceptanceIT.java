package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the LlmGatewayAdapter — the HTTP adapter that constructs a structured
 * underwriting prompt, calls the LLM API, and parses the JSON response into an {@link LlmDecision}.
 */
@DisplayName("LLM Gateway Adapter")
class LlmGatewayAdapterAcceptanceIT {

  private static final String LLM_BASE_URL = "http://llm-service";

  private MockRestServiceServer llmServer;
  private LlmGatewayAdapter adapter;

  private final CreditReport creditReport = new CreditReport(720, new BigDecimal("15000.00"), 4);

  private final EmploymentHistory employmentHistory =
      new EmploymentHistory("Acme Corp", 5, new BigDecimal("84000.00"));

  private final FinancialData financialData =
      new FinancialData(
          new BigDecimal("7000.00"), new BigDecimal("3500.00"), new BigDecimal("120000.00"));

  private final List<String> policies =
      List.of(
          "Maximum debt-to-income ratio: 43%", "Minimum credit score: 620 for conventional loans");

  @BeforeEach
  void setUp() {
    RestClient.Builder llmBuilder = RestClient.builder().baseUrl(LLM_BASE_URL);
    llmServer = MockRestServiceServer.bindTo(llmBuilder).build();
    adapter = new LlmGatewayAdapter(llmBuilder.build());
  }

  @Nested
  @DisplayName(
      "Must send a structured prompt containing applicant data and policies"
          + " and return a parsed LlmDecision")
  class MustSendStructuredPromptAndReturnParsedLlmDecision {

    @Test
    @DisplayName(
        "The one where the LLM returns { \"eligible\": true, \"reason\": \"All criteria met\" }"
            + " — the adapter returns LlmDecision(true, \"All criteria met\")")
    void eligibleDecisionReturnedWhenAllCriteriaMet() {
      llmServer
          .expect(requestTo(LLM_BASE_URL + "/v1/chat/completions"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(
              withSuccess(
                  """
                  {
                    "choices": [
                      {
                        "message": {
                          "content": "{ \\"eligible\\": true, \\"reason\\": \\"All criteria met\\" }"
                        }
                      }
                    ]
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      LlmDecision decision =
          adapter.assess(creditReport, employmentHistory, financialData, policies);

      assertThat(decision.eligible()).isTrue();
      assertThat(decision.reason()).isEqualTo("All criteria met");
      llmServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the LLM returns"
            + " { \"eligible\": false, \"reason\": \"Debt-to-income ratio exceeds 43% policy limit\" }"
            + " — the adapter returns LlmDecision(false, \"Debt-to-income ratio exceeds 43% policy limit\")")
    void ineligibleDecisionReturnedWhenDtiExceeded() {
      llmServer
          .expect(requestTo(LLM_BASE_URL + "/v1/chat/completions"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(
              withSuccess(
                  """
                  {
                    "choices": [
                      {
                        "message": {
                          "content": "{ \\"eligible\\": false, \\"reason\\": \\"Debt-to-income ratio exceeds 43% policy limit\\" }"
                        }
                      }
                    ]
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      LlmDecision decision =
          adapter.assess(creditReport, employmentHistory, financialData, policies);

      assertThat(decision.eligible()).isFalse();
      assertThat(decision.reason()).isEqualTo("Debt-to-income ratio exceeds 43% policy limit");
      llmServer.verify();
    }
  }

  @Nested
  @DisplayName(
      "Must throw RuntimeException when the LLM response cannot be parsed into a valid decision")
  class MustThrowRuntimeExceptionWhenResponseCannotBeParsed {

    @Test
    @DisplayName(
        "The one where the LLM returns plain text instead of JSON"
            + " — the adapter throws RuntimeException so the workflow halts"
            + " and the application stays in ASSESSING status")
    void plainTextResponseThrowsRuntimeException() {
      llmServer
          .expect(requestTo(LLM_BASE_URL + "/v1/chat/completions"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(
              withSuccess(
                  """
                  {
                    "choices": [
                      {
                        "message": {
                          "content": "The borrower meets all criteria and is approved."
                        }
                      }
                    ]
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      assertThatThrownBy(
              () -> adapter.assess(creditReport, employmentHistory, financialData, policies))
          .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName(
        "The one where the LLM returns JSON missing the eligible field"
            + " — the adapter throws RuntimeException so the workflow halts"
            + " and the application stays in ASSESSING status")
    void jsonMissingEligibleFieldThrowsRuntimeException() {
      llmServer
          .expect(requestTo(LLM_BASE_URL + "/v1/chat/completions"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(
              withSuccess(
                  """
                  {
                    "choices": [
                      {
                        "message": {
                          "content": "{ \\"reason\\": \\"Debt-to-income ratio exceeds 43% policy limit\\" }"
                        }
                      }
                    ]
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      assertThatThrownBy(
              () -> adapter.assess(creditReport, employmentHistory, financialData, policies))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException when the LLM API is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the LLM API times out"
            + " — the adapter throws RuntimeException so the assessment workflow halts")
    void llmApiTimeoutThrowsRuntimeException() {
      llmServer
          .expect(requestTo(LLM_BASE_URL + "/v1/chat/completions"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(
              () -> adapter.assess(creditReport, employmentHistory, financialData, policies))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
