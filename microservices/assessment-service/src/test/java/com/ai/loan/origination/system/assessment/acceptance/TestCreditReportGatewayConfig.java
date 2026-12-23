package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link CreditReportGatewayPort} for acceptance tests.
 *
 * <p>Returns fixed credit report data matching the spec's "eligible" example. Set {@link
 * #simulateFailure} to {@code true} to simulate a Credit Report API timeout or error.
 */
@TestConfiguration
class TestCreditReportGatewayConfig {

  final AtomicBoolean simulateFailure = new AtomicBoolean(false);

  @Bean
  CreditReportGatewayPort creditReportGatewayPort() {
    return loanApplicationId -> {
      if (simulateFailure.get()) {
        throw new RuntimeException("Simulated Credit Report API timeout");
      }
      return new CreditReport(740, new BigDecimal("45000.00"), 3);
    };
  }
}
