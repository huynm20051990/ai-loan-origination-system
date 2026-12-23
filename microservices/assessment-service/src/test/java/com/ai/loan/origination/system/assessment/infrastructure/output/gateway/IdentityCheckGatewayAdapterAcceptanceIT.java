package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the IdentityCheckGatewayAdapter — the HTTP adapter that fetches borrower PII
 * from loan-application-service and calls the external Identity Check API.
 */
@DisplayName("Identity Check Gateway Adapter")
class IdentityCheckGatewayAdapterAcceptanceIT {

  private static final String LOAN_APP_BASE_URL = "http://loan-application-service";
  private static final String IDENTITY_CHECK_BASE_URL = "http://identity-check-service";

  private static final UUID LOAN_APP_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");

  /**
   * Full loan-application-service response — the adapter extracts the PII fields it needs to pass
   * to the Identity Check API.
   */
  private static final String LOAN_APP_RESPONSE =
      """
      {
        "id": "550e8400-e29b-41d4-a716-446655440001",
        "applicationNumber": "APP-001",
        "borrowerId": "borrower-a-user-id",
        "fullName": "Alice Borrower",
        "dateOfBirth": "1985-03-15",
        "ssn": "123-45-6789",
        "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
        "loanAmount": "350000.00",
        "status": { "value": "ASSESSING", "displayName": "Assessing" },
        "createdAt": "2026-12-23T10:00:00"
      }
      """;

  private MockRestServiceServer loanAppServer;
  private MockRestServiceServer identityCheckServer;
  private IdentityCheckGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder loanAppBuilder = RestClient.builder().baseUrl(LOAN_APP_BASE_URL);
    loanAppServer = MockRestServiceServer.bindTo(loanAppBuilder).build();

    RestClient.Builder identityCheckBuilder = RestClient.builder().baseUrl(IDENTITY_CHECK_BASE_URL);
    identityCheckServer = MockRestServiceServer.bindTo(identityCheckBuilder).build();

    adapter = new IdentityCheckGatewayAdapter(loanAppBuilder.build(), identityCheckBuilder.build());
  }

  @Nested
  @DisplayName(
      "Must call the Identity Check API with the borrower's details"
          + " and return whether identity is confirmed")
  class MustCallIdentityCheckApiAndReturnConfirmation {

    @Test
    @DisplayName(
        "The one where the Identity Check API confirms the borrower's identity"
            + " — the adapter returns true")
    void identityConfirmedReturnsTrue() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      identityCheckServer
          .expect(requestTo(IDENTITY_CHECK_BASE_URL + "/api/v1/identity-check"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(
              content()
                  .json(
                      """
                      {
                        "fullName": "Alice Borrower",
                        "dateOfBirth": "1985-03-15",
                        "ssn": "123-45-6789"
                      }
                      """))
          .andRespond(withSuccess("{\"confirmed\": true}", MediaType.APPLICATION_JSON));

      boolean result = adapter.checkIdentity(LOAN_APP_ID);

      assertThat(result).isTrue();
      loanAppServer.verify();
      identityCheckServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the Identity Check API says the identity is not confirmed"
            + " — the adapter returns false")
    void identityNotConfirmedReturnsFalse() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      identityCheckServer
          .expect(requestTo(IDENTITY_CHECK_BASE_URL + "/api/v1/identity-check"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(
              content()
                  .json(
                      """
                      {
                        "fullName": "Alice Borrower",
                        "dateOfBirth": "1985-03-15",
                        "ssn": "123-45-6789"
                      }
                      """))
          .andRespond(withSuccess("{\"confirmed\": false}", MediaType.APPLICATION_JSON));

      boolean result = adapter.checkIdentity(LOAN_APP_ID);

      assertThat(result).isFalse();
      loanAppServer.verify();
      identityCheckServer.verify();
    }
  }
}
