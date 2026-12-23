package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.IdentityCheckGatewayPort;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that fetches borrower PII from loan-application-service and calls the external
 * Identity Check API to verify the borrower's identity.
 */
public class IdentityCheckGatewayAdapter implements IdentityCheckGatewayPort {

  private final RestClient loanAppClient;
  private final RestClient identityCheckClient;

  /** Creates the adapter with pre-configured RestClient instances for each upstream service. */
  public IdentityCheckGatewayAdapter(RestClient loanAppClient, RestClient identityCheckClient) {
    this.loanAppClient = loanAppClient;
    this.identityCheckClient = identityCheckClient;
  }

  @Override
  public boolean checkIdentity(UUID loanApplicationId) {
    BorrowerProfile profile = fetchBorrowerProfile(loanApplicationId);
    IdentityCheckResponse response =
        Objects.requireNonNull(
            identityCheckClient
                .post()
                .uri("/api/v1/identity-check")
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    new IdentityCheckRequest(
                        profile.fullName(), profile.dateOfBirth(), profile.ssn()))
                .retrieve()
                .body(IdentityCheckResponse.class),
            "identity-check-service returned empty body");
    return response.confirmed();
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

  /** PII fields extracted from the loan-application-service response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record BorrowerProfile(String fullName, String dateOfBirth, String ssn) {}

  /** Request body sent to the Identity Check API. */
  record IdentityCheckRequest(String fullName, String dateOfBirth, String ssn) {}

  /** Minimal projection of the Identity Check API response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record IdentityCheckResponse(boolean confirmed) {}
}
