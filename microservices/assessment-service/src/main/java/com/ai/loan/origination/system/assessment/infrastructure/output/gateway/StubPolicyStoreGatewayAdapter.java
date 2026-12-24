package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stub {@link PolicyStoreGatewayPort} that reads lending policies from {@code
 * prompts/lending-policies.txt} under the configured agentic base path. Each non-empty line is
 * treated as one policy statement. Wired via {@link GatewayConfig} with
 * {@code @ConditionalOnMissingBean} so test configurations can override it.
 *
 * <p>TODO: replace with {@link PolicyStoreGatewayAdapter} (database-backed) when the {@code
 * lending_policy} table is populated and managed via a migration.
 */
public class StubPolicyStoreGatewayAdapter implements PolicyStoreGatewayPort {

  private static final Logger log = LoggerFactory.getLogger(StubPolicyStoreGatewayAdapter.class);

  private final Path policiesPath;

  StubPolicyStoreGatewayAdapter(String agenticBasePath) {
    this.policiesPath = Path.of(agenticBasePath, "prompts", "lending-policies.txt");
  }

  @Override
  public List<String> getPolicies() {
    log.warn(
        "StubPolicyStoreGatewayAdapter: returning policies from '{}'. "
            + "Replace with database-backed PolicyStoreGatewayAdapter when ready.",
        policiesPath);
    try {
      String content = Files.readString(policiesPath, StandardCharsets.UTF_8);
      return Arrays.stream(content.split("\\R"))
          .map(String::strip)
          .filter(line -> !line.isEmpty())
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to load lending policies from " + policiesPath, e);
    }
  }
}
