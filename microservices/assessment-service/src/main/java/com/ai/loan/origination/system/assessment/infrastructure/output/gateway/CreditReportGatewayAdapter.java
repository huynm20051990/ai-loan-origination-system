package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that calls the external Credit Report API to retrieve credit data for underwriting
 * using the borrower's SSN from the pre-fetched loan application data.
 */
public class CreditReportGatewayAdapter implements CreditReportGatewayPort {

  private final RestClient creditReportClient;

  /** Creates the adapter with a pre-configured RestClient for the Credit Report API. */
  public CreditReportGatewayAdapter(RestClient creditReportClient) {
    this.creditReportClient = creditReportClient;
  }

  @Override
  public CreditReport getCreditReport(LoanApplicationData loanApplication) {
    CreditReportApiResponse response =
        Objects.requireNonNull(
            creditReportClient
                .post()
                .uri("/api/v1/credit-report")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreditReportRequest(loanApplication.ssn()))
                .retrieve()
                .body(CreditReportApiResponse.class),
            "credit-report-service returned empty body");
    return new CreditReport(response.creditScore(), response.totalDebt(), response.openAccounts());
  }

  /** Request body sent to the Credit Report API. */
  record CreditReportRequest(String ssn) {}

  /** Projection of the Credit Report API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record CreditReportApiResponse(int creditScore, BigDecimal totalDebt, int openAccounts) {}
}
