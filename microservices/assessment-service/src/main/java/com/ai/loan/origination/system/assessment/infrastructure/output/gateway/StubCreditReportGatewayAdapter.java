package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Temporary stub — returns a hardcoded {@link CreditReport} until the real Credit Report API
 * endpoint is available. Wired via {@link GatewayConfig} with {@code @ConditionalOnMissingBean} so
 * test configurations can override it.
 *
 * <p>TODO: remove this stub and wire {@link CreditReportGatewayAdapter} in {@link GatewayConfig}
 * when the real endpoint is ready.
 */
public class StubCreditReportGatewayAdapter implements CreditReportGatewayPort {

  private static final Logger log = LoggerFactory.getLogger(StubCreditReportGatewayAdapter.class);

  @Override
  public CreditReport getCreditReport(UUID loanApplicationId) {
    log.warn(
        "StubCreditReportGatewayAdapter: returning hardcoded CreditReport for"
            + " loanApplicationId={}. Replace with real adapter when endpoint is available.",
        loanApplicationId);
    return new CreditReport(740, new BigDecimal("45000.00"), 3);
  }
}
