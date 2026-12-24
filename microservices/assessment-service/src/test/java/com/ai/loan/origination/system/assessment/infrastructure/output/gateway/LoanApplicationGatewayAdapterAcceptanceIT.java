package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the LoanApplicationGatewayAdapter — the HTTP adapter that calls
 * loan-application-service's REST API.
 */
@DisplayName("Loan Application Gateway Adapter")
class LoanApplicationGatewayAdapterAcceptanceIT {

  private static final String BASE_URL = "http://loan-application-service";

  private static final UUID LOAN_APP_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");

  private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

  private MockRestServiceServer server;
  private MockRestServiceServer writeServer;
  private LoanApplicationGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder readBuilder = RestClient.builder().baseUrl(BASE_URL);
    RestClient.Builder writeBuilder = RestClient.builder().baseUrl(BASE_URL);
    server = MockRestServiceServer.bindTo(readBuilder).build();
    writeServer = MockRestServiceServer.bindTo(writeBuilder).build();
    adapter = new LoanApplicationGatewayAdapter(readBuilder.build(), writeBuilder.build());
  }

  @Nested
  @DisplayName(
      "Must retrieve the application snapshot"
          + " by calling GET /api/v1/loan-applications/{id} exactly once")
  class MustRetrieveApplicationSnapshot {

    private static final String RESPONSE_BODY =
        """
        {
          "id": "550e8400-e29b-41d4-a716-446655440001",
          "applicationNumber": "APP-001",
          "borrowerId": "borrower-a-user-id",
          "fullName": "Alice Borrower",
          "email": "alice@example.com",
          "dateOfBirth": "1985-03-15",
          "ssn": "123-45-6789",
          "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
          "loanAmount": "350000.00",
          "status": { "value": "SUBMITTED", "displayName": "Submitted" },
          "createdAt": "2026-12-23T10:00:00"
        }
        """;

    @Test
    @DisplayName(
        "The one where loan-application-service returns 200"
            + " — the adapter maps all fields into a single LoanApplicationData in one HTTP call")
    void returns200MapsAllFields() {
      server
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(RESPONSE_BODY, MediaType.APPLICATION_JSON));

      LoanApplicationData data = adapter.getLoanApplication(LOAN_APP_ID);

      assertThat(data.status()).isEqualTo(LoanApplicationStatus.SUBMITTED);
      assertThat(data.borrowerId()).isEqualTo("borrower-a-user-id");
      assertThat(data.fullName()).isEqualTo("Alice Borrower");
      assertThat(data.dateOfBirth()).isEqualTo("1985-03-15");
      assertThat(data.ssn()).isEqualTo("123-45-6789");
      server.verify();
    }

    @Test
    @DisplayName(
        "The one where loan-application-service returns 404"
            + " — the adapter throws ResourceNotFoundException")
    void returns404ThrowsResourceNotFoundException() {
      server
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + UNKNOWN_ID))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> adapter.getLoanApplication(UNKNOWN_ID))
          .isInstanceOf(ResourceNotFoundException.class);
    }
  }

  @Nested
  @DisplayName("Must map ApplicationStatus.value to LoanApplicationStatus")
  class MustMapApplicationStatusValueToLoanApplicationStatus {

    @ParameterizedTest(name = "The one where the API returns {0} — the adapter maps it to {1}")
    @CsvSource({
      "SUBMITTED,        SUBMITTED",
      "ASSESSING,        ASSESSING",
      "PENDING_APPROVAL, PENDING_APPROVAL",
      "INELIGIBLE,       INELIGIBLE",
      "APPROVED,         APPROVED",
      "DENIED,           DENIED",
    })
    void statusMappings(String apiValue, String expectedDomainStatus) {
      String responseBody =
          """
          {
            "status": { "value": "%s", "displayName": "Whatever" },
            "borrowerId": "test-borrower",
            "fullName": "Test Borrower",
            "dateOfBirth": "1990-01-01",
            "ssn": "000-00-0000"
          }
          """
              .formatted(apiValue);

      server
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

      LoanApplicationData data = adapter.getLoanApplication(LOAN_APP_ID);

      assertThat(data.status()).isEqualTo(LoanApplicationStatus.valueOf(expectedDomainStatus));
      server.verify();
    }

    @Test
    @DisplayName(
        "The one where the API returns a value not in the domain enum (e.g. CLOSED)"
            + " — the adapter throws IllegalStateException")
    void unknownApiStatusThrowsIllegalStateException() {
      server
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(
              withSuccess(
                  """
                  {
                    "status": { "value": "CLOSED", "displayName": "Closed" },
                    "borrowerId": "test-borrower",
                    "fullName": "Test Borrower",
                    "dateOfBirth": "1990-01-01",
                    "ssn": "000-00-0000"
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      assertThatThrownBy(() -> adapter.getLoanApplication(LOAN_APP_ID))
          .isInstanceOf(IllegalStateException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must transition the application status"
          + " by calling PATCH /api/v1/loan-applications/{id}/status")
  class MustTransitionApplicationStatus {

    @Test
    @DisplayName(
        "The one where status is PENDING_APPROVAL"
            + " — the adapter sends { \"status\": \"PENDING_APPROVAL\" } with no reason field")
    void pendingApprovalSendsPatchWithStatusAndNoReason() {
      writeServer
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID + "/status"))
          .andExpect(method(HttpMethod.PATCH))
          .andExpect(content().json("{\"status\":\"PENDING_APPROVAL\"}", true))
          .andRespond(withSuccess());

      adapter.transitionApplicationStatus(
          LOAN_APP_ID, LoanApplicationStatus.PENDING_APPROVAL, null);

      writeServer.verify();
    }

    @Test
    @DisplayName(
        "The one where status is INELIGIBLE with a reason"
            + " — the adapter sends { \"status\": \"INELIGIBLE\","
            + " \"reason\": \"Debt-to-income ratio exceeds 43% policy limit\" },"
            + " both fields required")
    void ineligibleWithReasonSendsPatchWithStatusAndReason() {
      writeServer
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID + "/status"))
          .andExpect(method(HttpMethod.PATCH))
          .andExpect(
              content()
                  .json(
                      "{\"status\":\"INELIGIBLE\","
                          + "\"reason\":\"Debt-to-income ratio exceeds 43% policy limit\"}",
                      true))
          .andRespond(withSuccess());

      adapter.transitionApplicationStatus(
          LOAN_APP_ID,
          LoanApplicationStatus.INELIGIBLE,
          "Debt-to-income ratio exceeds 43% policy limit");

      writeServer.verify();
    }

    @Test
    @DisplayName(
        "The one where loan-application-service returns 422 (invalid transition)"
            + " — the adapter throws InvalidStateTransitionException")
    void returns422ThrowsInvalidStateTransitionException() {
      writeServer
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID + "/status"))
          .andExpect(method(HttpMethod.PATCH))
          .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

      assertThatThrownBy(
              () ->
                  adapter.transitionApplicationStatus(
                      LOAN_APP_ID, LoanApplicationStatus.PENDING_APPROVAL, null))
          .isInstanceOf(InvalidStateTransitionException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException"
          + " when loan-application-service is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the connection times out"
            + " — the adapter throws RuntimeException"
            + " so the assessment workflow halts and leaves the application in ASSESSING status")
    void connectionTimeoutThrowsRuntimeException() {
      server
          .expect(requestTo(BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(() -> adapter.getLoanApplication(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class)
          .isNotInstanceOf(ResourceNotFoundException.class);
    }
  }
}
