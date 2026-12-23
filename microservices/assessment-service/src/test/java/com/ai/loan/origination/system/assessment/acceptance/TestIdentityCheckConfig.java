package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link IdentityCheckGatewayPort} for acceptance tests.
 *
 * <p>Returns {@code false} for {@link
 * TestLoanApplicationGatewayConfig#SUBMITTED_APP_IDENTITY_FAILS} and {@code true} for all other
 * loan application IDs.
 */
@TestConfiguration
class TestIdentityCheckConfig {

  @Bean
  IdentityCheckGatewayPort identityCheckGatewayPort() {
    return loanApplicationId ->
        !TestLoanApplicationGatewayConfig.SUBMITTED_APP_IDENTITY_FAILS.equals(loanApplicationId);
  }
}
