package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import java.math.BigDecimal;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link EmploymentHistoryGatewayPort} for acceptance tests.
 *
 * <p>Returns fixed employment history data matching the spec's "eligible" example.
 */
@TestConfiguration
class TestEmploymentHistoryGatewayConfig {

  @Bean
  EmploymentHistoryGatewayPort employmentHistoryGatewayPort() {
    return loanApplicationId -> new EmploymentHistory("Acme Corp", 5, new BigDecimal("95000.00"));
  }
}
