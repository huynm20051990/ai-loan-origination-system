package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

/**
 * Acceptance tests for the LlmGatewayAdapter — the Spring AI adapter that constructs a structured
 * underwriting prompt, calls the LLM via {@link ChatClient}, and parses the JSON response into an
 * {@link LlmDecision}.
 */
@DisplayName("LLM Gateway Adapter")
class LlmGatewayAdapterAcceptanceIT {

  private ChatClient.CallResponseSpec callResponseSpec;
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
    ChatClient chatClient = mock(ChatClient.class);
    ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
    callResponseSpec = mock(ChatClient.CallResponseSpec.class);

    given(chatClient.prompt()).willReturn(requestSpec);
    given(requestSpec.user(anyString())).willReturn(requestSpec);
    given(requestSpec.call()).willReturn(callResponseSpec);

    String agenticBasePath =
        java.nio.file.Path.of(System.getProperty("user.dir"), "..", "..", "agentic")
            .normalize()
            .toString();
    adapter = new LlmGatewayAdapter(chatClient, agenticBasePath);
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
      given(callResponseSpec.content())
          .willReturn("{ \"eligible\": true, \"reason\": \"All criteria met\" }");

      LlmDecision decision =
          adapter.assess(creditReport, employmentHistory, financialData, policies);

      assertThat(decision.eligible()).isTrue();
      assertThat(decision.reason()).isEqualTo("All criteria met");
    }

    @Test
    @DisplayName(
        "The one where the LLM returns"
            + " { \"eligible\": false, \"reason\": \"Debt-to-income ratio exceeds 43% policy limit\" }"
            + " — the adapter returns LlmDecision(false, \"Debt-to-income ratio exceeds 43% policy limit\")")
    void ineligibleDecisionReturnedWhenDtiExceeded() {
      given(callResponseSpec.content())
          .willReturn(
              "{ \"eligible\": false,"
                  + " \"reason\": \"Debt-to-income ratio exceeds 43% policy limit\" }");

      LlmDecision decision =
          adapter.assess(creditReport, employmentHistory, financialData, policies);

      assertThat(decision.eligible()).isFalse();
      assertThat(decision.reason()).isEqualTo("Debt-to-income ratio exceeds 43% policy limit");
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
      given(callResponseSpec.content())
          .willReturn("The borrower meets all criteria and is approved.");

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
      given(callResponseSpec.content())
          .willReturn("{ \"reason\": \"Debt-to-income ratio exceeds 43% policy limit\" }");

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
      given(callResponseSpec.content()).willThrow(new RuntimeException("Connection timed out"));

      assertThatThrownBy(
              () -> adapter.assess(creditReport, employmentHistory, financialData, policies))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
