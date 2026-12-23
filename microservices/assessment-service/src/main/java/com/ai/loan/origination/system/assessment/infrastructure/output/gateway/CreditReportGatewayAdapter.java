package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.CreditReportGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that fetches the borrower's SSN from loan-application-service and calls the external
 * Credit Report API to retrieve credit data for underwriting.
 */
public class CreditReportGatewayAdapter implements CreditReportGatewayPort {

  private final RestClient loanAppClient;
  private final RestClient creditReportClient;

  /** Creates the adapter with pre-configured RestClient instances for each upstream service. */
  public CreditReportGatewayAdapter(RestClient loanAppClient, RestClient creditReportClient) {
    this.loanAppClient = loanAppClient;
    this.creditReportClient = creditReportClient;
  }

  @Override
  public CreditReport getCreditReport(UUID loanApplicationId) {
    BorrowerSsn borrower = fetchBorrowerSsn(loanApplicationId);
    CreditReportApiResponse response =
        Objects.requireNonNull(
            creditReportClient
                .post()
                .uri("/api/v1/credit-report")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreditReportRequest(borrower.ssn()))
                .retrieve()
                .body(CreditReportApiResponse.class),
            "credit-report-service returned empty body");
    return new CreditReport(response.creditScore(), response.totalDebt(), response.openAccounts());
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

  /** Request body sent to the Credit Report API. */
  record CreditReportRequest(String ssn) {}

  /** Projection of the Credit Report API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record CreditReportApiResponse(int creditScore, BigDecimal totalDebt, int openAccounts) {}
}
