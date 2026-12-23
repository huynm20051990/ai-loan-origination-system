package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link LlmGatewayPort} for acceptance tests.
 *
 * <p>Returns a fixed eligible decision by default. Set {@link #simulateParseFailure} to {@code
 * true} to simulate an unparseable LLM response (throws {@link IllegalStateException}). Set {@link
 * #simulateIneligibleDecision} to {@code true} to return an ineligible decision with a fixed
 * reason. Both flags are reset in the outer {@code @BeforeEach} of {@link
 * StartAssessmentAcceptanceIT}.
 */
@TestConfiguration
class TestLlmGatewayConfig {

  final AtomicBoolean simulateParseFailure = new AtomicBoolean(false);
  final AtomicBoolean simulateIneligibleDecision = new AtomicBoolean(false);

  /**
   * When {@code true}, the stub returns an ineligible decision whose reason text contains a raw SSN
   * number, simulating a third-party LLM response that leaks PII. Used by SSN non-persistence
   * tests.
   */
  final AtomicBoolean simulateSsnInReason = new AtomicBoolean(false);

  @Bean
  LlmGatewayPort llmGatewayPort() {
    return (creditReport, employmentHistory, financialData, policies) -> {
      if (simulateParseFailure.get()) {
        throw new IllegalStateException("Simulated unparseable LLM response");
      }
      if (simulateIneligibleDecision.get()) {
        return new LlmDecision(false, "Debt-to-income ratio exceeds 43% policy limit");
      }
      if (simulateSsnInReason.get()) {
        return new LlmDecision(
            false, "Application denied. SSN 123-45-6789 found in derogatory public records.");
      }
      return new LlmDecision(true, "All criteria met");
    };
  }
}
