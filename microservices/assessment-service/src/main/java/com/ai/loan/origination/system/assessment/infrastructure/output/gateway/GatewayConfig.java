package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires gateway adapter beans. Stubs are registered with {@code @ConditionalOnMissingBean} so test
 * configurations can substitute real or controlled implementations.
 */
@Configuration
class GatewayConfig {

  /**
   * Temporary stub — returns {@code true} for all identity checks until the real endpoint is
   * provisioned. TODO: replace with a real {@link IdentityCheckGatewayAdapter} bean when ready.
   */
  @Bean
  @ConditionalOnMissingBean(IdentityCheckGatewayPort.class)
  IdentityCheckGatewayPort identityCheckGatewayPort() {
    return new StubIdentityCheckGatewayAdapter();
  }

  /**
   * Temporary stub — returns a hardcoded credit report until the real endpoint is provisioned.
   * TODO: replace with a real {@link CreditReportGatewayAdapter} bean when ready.
   */
  @Bean
  @ConditionalOnMissingBean(CreditReportGatewayPort.class)
  CreditReportGatewayPort creditReportGatewayPort() {
    return new StubCreditReportGatewayAdapter();
  }

  /**
   * Temporary stub — returns a hardcoded employment history until the real endpoint is provisioned.
   * TODO: replace with a real {@link EmploymentHistoryGatewayAdapter} bean when ready.
   */
  @Bean
  @ConditionalOnMissingBean(EmploymentHistoryGatewayPort.class)
  EmploymentHistoryGatewayPort employmentHistoryGatewayPort() {
    return new StubEmploymentHistoryGatewayAdapter();
  }

  /**
   * Temporary stub — returns hardcoded financial data until the real endpoint is provisioned. TODO:
   * replace with a real {@link FinancialDataGatewayAdapter} bean when ready.
   */
  @Bean
  @ConditionalOnMissingBean(FinancialDataGatewayPort.class)
  FinancialDataGatewayPort financialDataGatewayPort() {
    return new StubFinancialDataGatewayAdapter();
  }

  /**
   * Reads lending policies from the prompt template at {@code agentic/prompts/lending-policies.txt}
   * on the classpath. TODO: replace with {@link
   * com.ai.loan.origination.system.assessment.infrastructure.output.persistence.PolicyStoreGatewayAdapter}
   * (database-backed) when the {@code lending_policy} table is populated and managed via a
   * migration.
   */
  @Bean
  @ConditionalOnMissingBean(PolicyStoreGatewayPort.class)
  PolicyStoreGatewayPort policyStoreGatewayPort() {
    return new StubPolicyStoreGatewayAdapter();
  }
}
