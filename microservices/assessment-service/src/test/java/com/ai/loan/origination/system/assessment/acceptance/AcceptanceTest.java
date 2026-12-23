package com.ai.loan.origination.system.assessment.acceptance;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

/**
 * Base class for acceptance tests. Loads the full Spring context with stub configurations wired in
 * to bypass JWT auth and replace external dependencies with in-memory stubs.
 */
@SpringBootTest(
    classes = {
      TestSecurityConfig.class,
      TestLoanApplicationGatewayConfig.class,
      TestIdentityCheckConfig.class,
      TestAssessmentRepositoryConfig.class,
      TestCreditReportGatewayConfig.class,
      TestEmploymentHistoryGatewayConfig.class,
      TestFinancialDataGatewayConfig.class,
      TestPolicyStoreConfig.class,
      TestLlmGatewayConfig.class
    })
@AutoConfigureMockMvc
abstract class AcceptanceTest {
  // No members — annotations configure the full Spring context.
}
