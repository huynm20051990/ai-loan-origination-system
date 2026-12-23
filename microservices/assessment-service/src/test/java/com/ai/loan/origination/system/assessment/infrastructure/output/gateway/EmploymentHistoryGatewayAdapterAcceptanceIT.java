package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the EmploymentHistoryGatewayAdapter — the HTTP adapter that fetches the
 * borrower's SSN and full name from loan-application-service and calls the external Employment
 * History API.
 */
@DisplayName("Employment History Gateway Adapter")
class EmploymentHistoryGatewayAdapterAcceptanceIT {

  private static final String LOAN_APP_BASE_URL = "http://loan-application-service";
  private static final String EMPLOYMENT_HISTORY_BASE_URL = "http://employment-history-service";

  private static final UUID LOAN_APP_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");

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
  private MockRestServiceServer employmentHistoryServer;
  private EmploymentHistoryGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder loanAppBuilder = RestClient.builder().baseUrl(LOAN_APP_BASE_URL);
    loanAppServer = MockRestServiceServer.bindTo(loanAppBuilder).build();

    RestClient.Builder employmentHistoryBuilder =
        RestClient.builder().baseUrl(EMPLOYMENT_HISTORY_BASE_URL);
    employmentHistoryServer = MockRestServiceServer.bindTo(employmentHistoryBuilder).build();

    adapter =
        new EmploymentHistoryGatewayAdapter(
            loanAppBuilder.build(), employmentHistoryBuilder.build());
  }

  @Nested
  @DisplayName(
      "Must call the Employment History API with the borrower's SSN and full name"
          + " and return an EmploymentHistory")
  class MustCallEmploymentHistoryApiAndReturnEmploymentHistory {

    @Test
    @DisplayName(
        "The one where the Employment History API returns a valid record"
            + " — the adapter returns EmploymentHistory with currentEmployer, yearsEmployed,"
            + " and annualSalary populated")
    void validRecordReturnsEmploymentHistory() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      employmentHistoryServer
          .expect(requestTo(EMPLOYMENT_HISTORY_BASE_URL + "/api/v1/employment-history"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(
              content()
                  .json(
                      """
                      { "ssn": "123-45-6789", "fullName": "Alice Borrower" }
                      """))
          .andRespond(
              withSuccess(
                  """
                  {
                    "currentEmployer": "Acme Corp",
                    "yearsEmployed": 5,
                    "annualSalary": "85000.00"
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      EmploymentHistory result = adapter.getEmploymentHistory(LOAN_APP_ID);

      assertThat(result.currentEmployer()).isEqualTo("Acme Corp");
      assertThat(result.yearsEmployed()).isEqualTo(5);
      assertThat(result.annualSalary()).isEqualByComparingTo(new BigDecimal("85000.00"));
      loanAppServer.verify();
      employmentHistoryServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the borrower has no verifiable employment record"
            + " — the adapter throws RuntimeException so the workflow halts")
    void noEmploymentRecordThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      employmentHistoryServer
          .expect(requestTo(EMPLOYMENT_HISTORY_BASE_URL + "/api/v1/employment-history"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> adapter.getEmploymentHistory(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException"
          + " when the Employment History API is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the Employment History API times out"
            + " — the adapter throws RuntimeException"
            + " so the assessment workflow halts and the application stays in ASSESSING status")
    void employmentHistoryApiTimeoutThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      employmentHistoryServer
          .expect(requestTo(EMPLOYMENT_HISTORY_BASE_URL + "/api/v1/employment-history"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(() -> adapter.getEmploymentHistory(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
