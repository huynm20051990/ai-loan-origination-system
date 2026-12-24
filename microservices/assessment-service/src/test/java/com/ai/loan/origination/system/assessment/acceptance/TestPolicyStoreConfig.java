package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link PolicyStoreGatewayPort} for acceptance tests.
 *
 * <p>Returns a fixed list of lending policies and tracks how many times it was called via {@link
 * #callCount}. Tests can reset the counter with {@code callCount.set(0)} in a {@code @BeforeEach}
 * and then assert it equals 1 after triggering the workflow.
 */
@TestConfiguration
class TestPolicyStoreConfig {

  final AtomicInteger callCount = new AtomicInteger(0);

  @Bean
  PolicyStoreGatewayPort policyStoreGatewayPort() {
    return () -> {
      callCount.incrementAndGet();
      return List.of(
          "Max debt-to-income ratio: 43%",
          "Minimum credit score: 620", "Minimum employment duration: 2 years");
    };
  }
}
