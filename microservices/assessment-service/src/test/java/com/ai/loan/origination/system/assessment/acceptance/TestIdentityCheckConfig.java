package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link IdentityCheckGatewayPort} for acceptance tests.
 *
 * <p>Returns {@code false} when the loan application carries {@link
 * TestLoanApplicationGatewayConfig#IDENTITY_FAIL_SSN} (i.e. the {@link
 * TestLoanApplicationGatewayConfig#SUBMITTED_APP_IDENTITY_FAILS} sentinel), and {@code true} for
 * all other applications.
 */
@TestConfiguration
class TestIdentityCheckConfig {

  @Bean
  IdentityCheckGatewayPort identityCheckGatewayPort() {
    return loanApplication ->
        !TestLoanApplicationGatewayConfig.IDENTITY_FAIL_SSN.equals(loanApplication.ssn());
  }
}
