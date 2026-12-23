package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.FinancialDataGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that fetches the borrower's SSN from loan-application-service and calls the external
 * Financial Data API to retrieve financial data for underwriting.
 */
public class FinancialDataGatewayAdapter implements FinancialDataGatewayPort {

  private final RestClient loanAppClient;
  private final RestClient financialDataClient;

  /** Creates the adapter with pre-configured RestClient instances for each upstream service. */
  public FinancialDataGatewayAdapter(RestClient loanAppClient, RestClient financialDataClient) {
    this.loanAppClient = loanAppClient;
    this.financialDataClient = financialDataClient;
  }

  @Override
  public FinancialData getFinancialData(UUID loanApplicationId) {
    BorrowerSsn borrower = fetchBorrowerSsn(loanApplicationId);
    FinancialDataApiResponse response =
        Objects.requireNonNull(
            financialDataClient
                .post()
                .uri("/api/v1/financial-data")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new FinancialDataRequest(borrower.ssn()))
                .retrieve()
                .body(FinancialDataApiResponse.class),
            "financial-data-service returned empty body");
    return new FinancialData(
        response.monthlyIncome(), response.monthlyExpenses(), response.assets());
  }

  private BorrowerSsn fetchBorrowerSsn(UUID loanApplicationId) {
    return Objects.requireNonNull(
        loanAppClient
            .get()
            .uri("/api/v1/loan-applications/{id}", loanApplicationId)
            .retrieve()
            .body(BorrowerSsn.class),
        "loan-application-service returned empty body for id " + loanApplicationId);
  }

  /** SSN extracted from the loan-application-service response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record BorrowerSsn(String ssn) {}

  /** Request body sent to the Financial Data API. */
  record FinancialDataRequest(String ssn) {}

  /** Projection of the Financial Data API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record FinancialDataApiResponse(
      BigDecimal monthlyIncome, BigDecimal monthlyExpenses, BigDecimal assets) {}
}
