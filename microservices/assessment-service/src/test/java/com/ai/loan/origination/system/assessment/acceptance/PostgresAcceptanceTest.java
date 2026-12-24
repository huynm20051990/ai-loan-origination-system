package com.ai.loan.origination.system.assessment.acceptance;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for acceptance tests that require a real PostgreSQL database.
 *
 * <p>Loads the full Spring context with stub configurations for all external ports <em>except</em>
 * the assessment repository, which is intentionally left out so the production JPA adapter is
 * exercised. Uses the singleton container pattern — the container is started once per JVM, not per
 * test class — to prevent Spring's cached context from being invalidated between subclasses.
 */
@SpringBootTest(
    classes = {
      TestSecurityConfig.class,
      TestLoanApplicationGatewayConfig.class,
      TestIdentityCheckConfig.class,
      TestCreditReportGatewayConfig.class,
      TestEmploymentHistoryGatewayConfig.class,
      TestFinancialDataGatewayConfig.class,
      TestPolicyStoreConfig.class,
      TestLlmGatewayConfig.class
    },
    properties = {"spring.autoconfigure.exclude=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
abstract class PostgresAcceptanceTest {

  static final PostgreSQLContainer<?> POSTGRES;

  static {
    POSTGRES = new PostgreSQLContainer<>("postgres:17").withReuse(true);
    POSTGRES.start();
  }

  /** Registers the Testcontainers JDBC URL, username, and password into the Spring environment. */
  @DynamicPropertySource
  static void registerDatasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }
}
