package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

/**
 * Stub {@link PolicyStoreGatewayPort} that reads lending policies from the prompt template file at
 * {@code agentic/prompts/lending-policies.txt} on the classpath. Each non-empty line is treated as
 * one policy statement. Wired via {@link GatewayConfig} with {@code @ConditionalOnMissingBean} so
 * test configurations can override it.
 *
 * <p>TODO: replace with {@link PolicyStoreGatewayAdapter} (database-backed) when the {@code
 * lending_policy} table is populated and managed via a migration.
 */
public class StubPolicyStoreGatewayAdapter implements PolicyStoreGatewayPort {

  private static final Logger log = LoggerFactory.getLogger(StubPolicyStoreGatewayAdapter.class);
  private static final String POLICIES_PATH = "agentic/prompts/lending-policies.txt";

  @Override
  public List<String> getPolicies() {
    log.warn(
        "StubPolicyStoreGatewayAdapter: returning policies from prompt template '{}'. "
            + "Replace with database-backed PolicyStoreGatewayAdapter when ready.",
        POLICIES_PATH);
    try {
      String content =
          new ClassPathResource(POLICIES_PATH).getContentAsString(StandardCharsets.UTF_8);
      return Arrays.stream(content.split("\\R"))
          .map(String::strip)
          .filter(line -> !line.isEmpty())
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to load lending policies from " + POLICIES_PATH, e);
    }
  }
}
