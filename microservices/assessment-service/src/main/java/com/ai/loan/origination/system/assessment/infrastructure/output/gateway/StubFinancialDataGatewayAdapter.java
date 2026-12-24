package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Temporary stub — returns a hardcoded {@link FinancialData} until the real Financial Data API
 * endpoint is available. Wired via {@link GatewayConfig} with {@code @ConditionalOnMissingBean} so
 * test configurations can override it.
 *
 * <p>TODO: remove this stub and wire {@link FinancialDataGatewayAdapter} in {@link GatewayConfig}
 * when the real endpoint is ready.
 */
public class StubFinancialDataGatewayAdapter implements FinancialDataGatewayPort {

  private static final Logger log = LoggerFactory.getLogger(StubFinancialDataGatewayAdapter.class);

  @Override
  public FinancialData getFinancialData(LoanApplicationData loanApplication) {
    log.warn(
        "StubFinancialDataGatewayAdapter: returning hardcoded FinancialData for borrowerId={}."
            + " Replace with real adapter when endpoint is available.",
        loanApplication.borrowerId());
    return new FinancialData(
        new BigDecimal("7916.67"), new BigDecimal("3200.00"), new BigDecimal("120000.00"));
  }
}
