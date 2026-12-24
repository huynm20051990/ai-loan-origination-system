package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import com.ai.loan.origination.system.assessment.infrastructure.output.persistence.LendingPolicyJpaEntity;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Acceptance tests for the PolicyStoreGatewayAdapter — the JPA adapter that reads active lending
 * policies from the assessment-service's own PostgreSQL database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(PolicyStoreGatewayAdapter.class)
// The shared test application.properties excludes JPA autoconfiguration for in-memory stub tests;
// clear that exclusion here so @DataJpaTest can wire up a real DataSource and EntityManagerFactory.
// ddl-auto=create-drop creates the schema from @Entity classes (no Flyway migration required).
@TestPropertySource(
    properties = {"spring.autoconfigure.exclude=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@DisplayName("Policy Store Gateway Adapter")
class PolicyStoreGatewayAdapterAcceptanceIT {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17").withReuse(true);

  @Autowired private TestEntityManager em;

  @Autowired private PolicyStoreGatewayPort adapter;

  @Nested
  @DisplayName(
      "Must return all currently active lending policies as a list of human-readable statements")
  class MustReturnAllActivePolicesAsStatements {

    @Test
    @DisplayName(
        "The one where the policy store contains active policies"
            + " — the adapter returns a non-empty list of policy statements")
    void activePoliciesReturnedAsStatements() {
      em.persistAndFlush(new LendingPolicyJpaEntity("Maximum debt-to-income ratio: 43%", true));
      em.persistAndFlush(new LendingPolicyJpaEntity("Minimum credit score: 620", true));
      em.persistAndFlush(new LendingPolicyJpaEntity("Discontinued policy: LTV > 100%", false));

      List<String> policies = adapter.getPolicies();

      assertThat(policies)
          .containsExactlyInAnyOrder(
              "Maximum debt-to-income ratio: 43%", "Minimum credit score: 620");
    }

    @Test
    @DisplayName(
        "The one where no policies are configured"
            + " — the adapter returns an empty list (the LLM receives no policy constraints)")
    void noPoliciesReturnsEmptyList() {
      List<String> policies = adapter.getPolicies();

      assertThat(policies).isEmpty();
    }
  }

  @Nested
  @DisplayName("Must propagate failures as RuntimeException when the policy store is unreachable")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the policy store database is unavailable"
            + " — the adapter throws RuntimeException so the assessment workflow halts")
    void databaseUnavailableThrowsRuntimeException() {
      em.getEntityManager().createNativeQuery("DROP TABLE lending_policy").executeUpdate();

      assertThatThrownBy(() -> adapter.getPolicies()).isInstanceOf(RuntimeException.class);
    }
  }
}
