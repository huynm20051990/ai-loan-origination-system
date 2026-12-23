package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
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
 * Acceptance tests for the CreditReportGatewayAdapter — the HTTP adapter that fetches the
 * borrower's SSN from loan-application-service and calls the external Credit Report API.
 */
@DisplayName("Credit Report Gateway Adapter")
class CreditReportGatewayAdapterAcceptanceIT {

  private static final String LOAN_APP_BASE_URL = "http://loan-application-service";
  private static final String CREDIT_REPORT_BASE_URL = "http://credit-report-service";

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
  private MockRestServiceServer creditReportServer;
  private CreditReportGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder loanAppBuilder = RestClient.builder().baseUrl(LOAN_APP_BASE_URL);
    loanAppServer = MockRestServiceServer.bindTo(loanAppBuilder).build();

    RestClient.Builder creditReportBuilder = RestClient.builder().baseUrl(CREDIT_REPORT_BASE_URL);
    creditReportServer = MockRestServiceServer.bindTo(creditReportBuilder).build();

    adapter = new CreditReportGatewayAdapter(loanAppBuilder.build(), creditReportBuilder.build());
  }

  @Nested
  @DisplayName("Must call the Credit Report API with the borrower's SSN and return a CreditReport")
  class MustCallCreditReportApiAndReturnCreditReport {

    @Test
    @DisplayName(
        "The one where the Credit Report API returns a valid report"
            + " — the adapter returns CreditReport with creditScore, totalDebt, and openAccounts"
            + " populated")
    void validReportReturnsCreditReport() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      creditReportServer
          .expect(requestTo(CREDIT_REPORT_BASE_URL + "/api/v1/credit-report"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(content().json("{\"ssn\": \"123-45-6789\"}"))
          .andRespond(
              withSuccess(
                  """
                  {
                    "creditScore": 720,
                    "totalDebt": "45000.00",
                    "openAccounts": 3
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      CreditReport result = adapter.getCreditReport(LOAN_APP_ID);

      assertThat(result.creditScore()).isEqualTo(720);
      assertThat(result.totalDebt()).isEqualByComparingTo(new BigDecimal("45000.00"));
      assertThat(result.openAccounts()).isEqualTo(3);
      loanAppServer.verify();
      creditReportServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the borrower has no credit history"
            + " — the adapter throws RuntimeException so the workflow halts")
    void noCreditHistoryThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      creditReportServer
          .expect(requestTo(CREDIT_REPORT_BASE_URL + "/api/v1/credit-report"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> adapter.getCreditReport(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException"
          + " when the Credit Report API is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the Credit Report API times out"
            + " — the adapter throws RuntimeException"
            + " so the assessment workflow halts and the application stays in ASSESSING status")
    void creditReportApiTimeoutThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      creditReportServer
          .expect(requestTo(CREDIT_REPORT_BASE_URL + "/api/v1/credit-report"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(() -> adapter.getCreditReport(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
