package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import java.math.BigDecimal;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link FinancialDataGatewayPort} for acceptance tests.
 *
 * <p>Returns fixed financial data matching the spec's "eligible" example.
 */
@TestConfiguration
class TestFinancialDataGatewayConfig {

  @Bean
  FinancialDataGatewayPort financialDataGatewayPort() {
    return loanApplicationId ->
        new FinancialData(
            new BigDecimal("7916.67"), new BigDecimal("3200.00"), new BigDecimal("120000.00"));
  }
}
