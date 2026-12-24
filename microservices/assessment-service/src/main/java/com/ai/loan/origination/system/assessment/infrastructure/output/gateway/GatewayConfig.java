package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.LoanApplicationGatewayPort;
import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Wires gateway adapter beans. Stubs are registered with {@code @ConditionalOnMissingBean} so test
 * configurations can substitute real or controlled implementations.
 */
@Configuration
class GatewayConfig {

  /** HTTP adapter that calls loan-application-service to query and update loan applications. */
  @Bean
  @ConditionalOnMissingBean(LoanApplicationGatewayPort.class)
  LoanApplicationGatewayPort loanApplicationGatewayPort(
      @Value("${loan-application-service.base-url}") String baseUrl,
      @Value("${loan-application-service.service-account.keycloak-token-url}") String tokenUrl,
      @Value("${loan-application-service.service-account.client-id}") String clientId,
      @Value("${loan-application-service.service-account.username}") String username,
      @Value("${loan-application-service.service-account.password}") String password) {
    RestClient readClient =
        RestClient.builder()
            .baseUrl(baseUrl)
            .requestInterceptor(new BearerTokenPropagatingInterceptor())
            .build();
    RestClient tokenClient = RestClient.builder().baseUrl(tokenUrl).build();
    RestClient writeClient =
        RestClient.builder()
            .baseUrl(baseUrl)
            .requestInterceptor(
                new ServiceAccountTokenInterceptor(tokenClient, clientId, username, password))
            .build();
    return new LoanApplicationGatewayAdapter(readClient, writeClient);
  }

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
   * Reads lending policies from {@code prompts/lending-policies.txt} under the agentic base path.
   * TODO: replace with {@link PolicyStoreGatewayAdapter} (database-backed) when the {@code
   * lending_policy} table is populated and managed via a migration.
   */
  @Bean
  @ConditionalOnMissingBean(PolicyStoreGatewayPort.class)
  PolicyStoreGatewayPort policyStoreGatewayPort(
      @Value("${agentic.base-path:agentic}") String agenticBasePath) {
    return new StubPolicyStoreGatewayAdapter(agenticBasePath);
  }

  /**
   * LLM gateway backed by Google Gemini via Spring AI's {@link ChatClient}. The {@link ChatModel}
   * is auto-configured by {@code spring-ai-starter-model-google-genai}.
   */
  @Bean
  @ConditionalOnMissingBean(LlmGatewayPort.class)
  LlmGatewayPort llmGatewayPort(
      ChatModel chatModel, @Value("${agentic.base-path:agentic}") String agenticBasePath) {
    return new LlmGatewayAdapter(ChatClient.builder(chatModel).build(), agenticBasePath);
  }
}
