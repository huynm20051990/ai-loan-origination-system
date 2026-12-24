package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.EmploymentHistoryGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that calls the external Employment History API to retrieve employment data for
 * underwriting using the borrower's SSN and full name from the pre-fetched loan application data.
 */
public class EmploymentHistoryGatewayAdapter implements EmploymentHistoryGatewayPort {

  private final RestClient employmentHistoryClient;

  /** Creates the adapter with a pre-configured RestClient for the Employment History API. */
  public EmploymentHistoryGatewayAdapter(RestClient employmentHistoryClient) {
    this.employmentHistoryClient = employmentHistoryClient;
  }

  @Override
  public EmploymentHistory getEmploymentHistory(LoanApplicationData loanApplication) {
    EmploymentHistoryApiResponse response =
        Objects.requireNonNull(
            employmentHistoryClient
                .post()
                .uri("/api/v1/employment-history")
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    new EmploymentHistoryRequest(loanApplication.ssn(), loanApplication.fullName()))
                .retrieve()
                .body(EmploymentHistoryApiResponse.class),
            "employment-history-service returned empty body");
    return new EmploymentHistory(
        response.currentEmployer(), response.yearsEmployed(), response.annualSalary());
  }

  /** Request body sent to the Employment History API. */
  record EmploymentHistoryRequest(String ssn, String fullName) {}

  /** Projection of the Employment History API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record EmploymentHistoryApiResponse(
      String currentEmployer, int yearsEmployed, BigDecimal annualSalary) {}
}
