package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that calls the external Identity Check API to verify the borrower's identity using
 * PII from the pre-fetched loan application data.
 */
public class IdentityCheckGatewayAdapter implements IdentityCheckGatewayPort {

  private final RestClient identityCheckClient;

  /** Creates the adapter with a pre-configured RestClient for the Identity Check API. */
  public IdentityCheckGatewayAdapter(RestClient identityCheckClient) {
    this.identityCheckClient = identityCheckClient;
  }

  @Override
  public boolean checkIdentity(LoanApplicationData loanApplication) {
    IdentityCheckResponse response =
        Objects.requireNonNull(
            identityCheckClient
                .post()
                .uri("/api/v1/identity-check")
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    new IdentityCheckRequest(
                        loanApplication.fullName(),
                        loanApplication.dateOfBirth(),
                        loanApplication.ssn()))
                .retrieve()
                .body(IdentityCheckResponse.class),
            "identity-check-service returned empty body");
    return response.confirmed();
  }

  /** Request body sent to the Identity Check API. */
  record IdentityCheckRequest(String fullName, String dateOfBirth, String ssn) {}

  /** Minimal projection of the Identity Check API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record IdentityCheckResponse(boolean confirmed) {}
}
