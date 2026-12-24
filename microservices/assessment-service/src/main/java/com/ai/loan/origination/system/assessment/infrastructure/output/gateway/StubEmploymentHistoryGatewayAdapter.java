package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Temporary stub — returns a hardcoded {@link EmploymentHistory} until the real Employment History
 * API endpoint is available. Wired via {@link GatewayConfig} with {@code @ConditionalOnMissingBean}
 * so test configurations can override it.
 *
 * <p>TODO: remove this stub and wire {@link EmploymentHistoryGatewayAdapter} in {@link
 * GatewayConfig} when the real endpoint is ready.
 */
public class StubEmploymentHistoryGatewayAdapter implements EmploymentHistoryGatewayPort {

  private static final Logger log =
      LoggerFactory.getLogger(StubEmploymentHistoryGatewayAdapter.class);

  @Override
  public EmploymentHistory getEmploymentHistory(LoanApplicationData loanApplication) {
    log.warn(
        "StubEmploymentHistoryGatewayAdapter: returning hardcoded EmploymentHistory for"
            + " borrowerId={}. Replace with real adapter when endpoint is available.",
        loanApplication.borrowerId());
    return new EmploymentHistory("Acme Corp", 5, new BigDecimal("95000.00"));
  }
}
