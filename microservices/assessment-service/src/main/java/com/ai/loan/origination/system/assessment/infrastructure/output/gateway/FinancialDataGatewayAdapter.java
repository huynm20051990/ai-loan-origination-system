package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that calls the external Financial Data API to retrieve financial data for
 * underwriting using the borrower's SSN from the pre-fetched loan application data.
 */
public class FinancialDataGatewayAdapter implements FinancialDataGatewayPort {

  private final RestClient financialDataClient;

  /** Creates the adapter with a pre-configured RestClient for the Financial Data API. */
  public FinancialDataGatewayAdapter(RestClient financialDataClient) {
    this.financialDataClient = financialDataClient;
  }

  @Override
  public FinancialData getFinancialData(LoanApplicationData loanApplication) {
    FinancialDataApiResponse response =
        Objects.requireNonNull(
            financialDataClient
                .post()
                .uri("/api/v1/financial-data")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new FinancialDataRequest(loanApplication.ssn()))
                .retrieve()
                .body(FinancialDataApiResponse.class),
            "financial-data-service returned empty body");
    return new FinancialData(
        response.monthlyIncome(), response.monthlyExpenses(), response.assets());
  }

  /** Request body sent to the Financial Data API. */
  record FinancialDataRequest(String ssn) {}

  /** Projection of the Financial Data API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record FinancialDataApiResponse(
      BigDecimal monthlyIncome, BigDecimal monthlyExpenses, BigDecimal assets) {}
}
