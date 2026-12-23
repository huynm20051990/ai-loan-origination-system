package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that fetches the borrower's SSN and full name from loan-application-service and
 * calls the external Employment History API to retrieve employment data for underwriting.
 */
public class EmploymentHistoryGatewayAdapter implements EmploymentHistoryGatewayPort {

  private final RestClient loanAppClient;
  private final RestClient employmentHistoryClient;

  /** Creates the adapter with pre-configured RestClient instances for each upstream service. */
  public EmploymentHistoryGatewayAdapter(
      RestClient loanAppClient, RestClient employmentHistoryClient) {
    this.loanAppClient = loanAppClient;
    this.employmentHistoryClient = employmentHistoryClient;
  }

  @Override
  public EmploymentHistory getEmploymentHistory(UUID loanApplicationId) {
    BorrowerProfile profile = fetchBorrowerProfile(loanApplicationId);
    EmploymentHistoryApiResponse response =
        Objects.requireNonNull(
            employmentHistoryClient
                .post()
                .uri("/api/v1/employment-history")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new EmploymentHistoryRequest(profile.ssn(), profile.fullName()))
                .retrieve()
                .body(EmploymentHistoryApiResponse.class),
            "employment-history-service returned empty body");
    return new EmploymentHistory(
        response.currentEmployer(), response.yearsEmployed(), response.annualSalary());
  }

  private BorrowerProfile fetchBorrowerProfile(UUID loanApplicationId) {
    return Objects.requireNonNull(
        loanAppClient
            .get()
            .uri("/api/v1/loan-applications/{id}", loanApplicationId)
            .retrieve()
            .body(BorrowerProfile.class),
        "loan-application-service returned empty body for id " + loanApplicationId);
  }

  /** SSN and full name extracted from the loan-application-service response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record BorrowerProfile(String ssn, String fullName) {}

  /** Request body sent to the Employment History API. */
  record EmploymentHistoryRequest(String ssn, String fullName) {}

  /** Projection of the Employment History API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record EmploymentHistoryApiResponse(
      String currentEmployer, int yearsEmployed, BigDecimal annualSalary) {}
}
