package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Temporary stub — always confirms identity until the real Identity Check API endpoint is
 * available. Wired via {@link GatewayConfig} with {@code @ConditionalOnMissingBean} so test
 * configurations can override it.
 *
 * <p>TODO: remove this stub and wire {@link IdentityCheckGatewayAdapter} in {@link GatewayConfig}
 * when the real endpoint is ready.
 */
public class StubIdentityCheckGatewayAdapter implements IdentityCheckGatewayPort {

  private static final Logger log = LoggerFactory.getLogger(StubIdentityCheckGatewayAdapter.class);

  @Override
  public boolean checkIdentity(LoanApplicationData loanApplication) {
    log.warn(
        "StubIdentityCheckGatewayAdapter: returning true for borrowerId={}."
            + " Replace with real adapter when endpoint is available.",
        loanApplication.borrowerId());
    return true;
  }
}
