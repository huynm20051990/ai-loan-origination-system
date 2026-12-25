package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the IdentityCheckGatewayAdapter — the HTTP adapter that calls the external
 * Identity Check API using borrower PII from the pre-fetched loan application data.
 */
@DisplayName("Identity Check Gateway Adapter")
class IdentityCheckGatewayAdapterAcceptanceIT {

  private static final String IDENTITY_CHECK_BASE_URL = "http://identity-check-service";

  private static final LoanApplicationData LOAN_APP =
      new LoanApplicationData(
          LoanApplicationStatus.ASSESSING,
          "borrower-a-user-id",
          "Alice Borrower",
          "1985-03-15",
          "123-45-6789");

  private MockRestServiceServer identityCheckServer;
  private IdentityCheckGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder identityCheckBuilder = RestClient.builder().baseUrl(IDENTITY_CHECK_BASE_URL);
    identityCheckServer = MockRestServiceServer.bindTo(identityCheckBuilder).build();
    adapter = new IdentityCheckGatewayAdapter(identityCheckBuilder.build());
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

      boolean result = adapter.checkIdentity(LOAN_APP);

      assertThat(result).isTrue();
      identityCheckServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the Identity Check API says the identity is not confirmed"
            + " — the adapter returns false")
    void identityNotConfirmedReturnsFalse() {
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

      boolean result = adapter.checkIdentity(LOAN_APP);

      assertThat(result).isFalse();
      identityCheckServer.verify();
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException"
          + " when the Identity Check API is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the Identity Check API times out"
            + " — the adapter throws RuntimeException"
            + " so the assessment workflow halts and the application stays in ASSESSING status")
    void identityCheckApiTimeoutThrowsRuntimeException() {
      identityCheckServer
          .expect(requestTo(IDENTITY_CHECK_BASE_URL + "/api/v1/identity-check"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(() -> adapter.checkIdentity(LOAN_APP))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
