package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.LoanApplicationGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter that calls loan-application-service to query and update loan applications.
 *
 * <p>Uses two separate {@link RestClient} instances: {@code readClient} propagates the end-user's
 * JWT (via {@link BearerTokenPropagatingInterceptor}) for read operations, and {@code writeClient}
 * uses a service-account token (via {@link ServiceAccountTokenInterceptor}) for status transitions
 * that require the BANKER role.
 */
public class LoanApplicationGatewayAdapter implements LoanApplicationGatewayPort {

  private final RestClient readClient;
  private final RestClient writeClient;

  /** Creates the adapter with separate read and write {@link RestClient} instances. */
  public LoanApplicationGatewayAdapter(RestClient readClient, RestClient writeClient) {
    this.readClient = readClient;
    this.writeClient = writeClient;
  }

  @Override
  public LoanApplicationData getLoanApplication(UUID loanApplicationId) {
    LoanAppDetails details = fetchApplication(loanApplicationId);
    String statusValue = details.status().value();
    LoanApplicationStatus status;
    try {
      status = LoanApplicationStatus.valueOf(statusValue);
    } catch (IllegalArgumentException e) {
      throw new IllegalStateException(
          "Unrecognised loan application status from API: " + statusValue);
    }
    return new LoanApplicationData(
        status, details.borrowerId(), details.fullName(), details.dateOfBirth(), details.ssn());
  }

  @Override
  public void transitionApplicationStatus(
      UUID loanApplicationId, LoanApplicationStatus newStatus, @Nullable String reason) {
    Map<String, String> body = new LinkedHashMap<>();
    body.put("status", newStatus.name());
    if (reason != null) {
      body.put("reason", reason);
    }
    writeClient
        .patch()
        .uri("/api/v1/loan-applications/{id}/status", loanApplicationId)
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .retrieve()
        .onStatus(
            status -> status == HttpStatus.UNPROCESSABLE_ENTITY,
            (req, res) -> {
              throw new InvalidStateTransitionException(
                  "Invalid state transition for loan application: " + loanApplicationId);
            })
        .toBodilessEntity();
  }

  private LoanAppDetails fetchApplication(UUID loanApplicationId) {
    LoanAppDetails details =
        readClient
            .get()
            .uri("/api/v1/loan-applications/{id}", loanApplicationId)
            .retrieve()
            .onStatus(
                status -> status == HttpStatus.NOT_FOUND,
                (req, res) -> {
                  throw new ResourceNotFoundException(
                      "Loan application not found: " + loanApplicationId);
                })
            .body(LoanAppDetails.class);
    return Objects.requireNonNull(details, "loan-application-service returned empty body");
  }

  /**
   * Full projection of a loan-application-service response — all fields needed by the assessment
   * workflow.
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record LoanAppDetails(
      StatusValue status, String borrowerId, String fullName, String dateOfBirth, String ssn) {

    /** Projection of the nested status object; only the machine-readable value is needed. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record StatusValue(String value) {}
  }
}
