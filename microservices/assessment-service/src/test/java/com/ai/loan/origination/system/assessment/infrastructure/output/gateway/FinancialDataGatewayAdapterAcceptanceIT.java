package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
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
 * Acceptance tests for the FinancialDataGatewayAdapter — the HTTP adapter that fetches the
 * borrower's SSN from loan-application-service and calls the external Financial Data API.
 */
@DisplayName("Financial Data Gateway Adapter")
class FinancialDataGatewayAdapterAcceptanceIT {

  private static final String LOAN_APP_BASE_URL = "http://loan-application-service";
  private static final String FINANCIAL_DATA_BASE_URL = "http://financial-data-service";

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
  private MockRestServiceServer financialDataServer;
  private FinancialDataGatewayAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder loanAppBuilder = RestClient.builder().baseUrl(LOAN_APP_BASE_URL);
    loanAppServer = MockRestServiceServer.bindTo(loanAppBuilder).build();

    RestClient.Builder financialDataBuilder = RestClient.builder().baseUrl(FINANCIAL_DATA_BASE_URL);
    financialDataServer = MockRestServiceServer.bindTo(financialDataBuilder).build();

    adapter = new FinancialDataGatewayAdapter(loanAppBuilder.build(), financialDataBuilder.build());
  }

  @Nested
  @DisplayName("Must call the Financial Data API with the borrower's SSN and return FinancialData")
  class MustCallFinancialDataApiAndReturnFinancialData {

    @Test
    @DisplayName(
        "The one where the Financial Data API returns a valid record"
            + " — the adapter returns FinancialData with monthlyIncome, monthlyExpenses,"
            + " and assets populated")
    void validRecordReturnsFinancialData() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      financialDataServer
          .expect(requestTo(FINANCIAL_DATA_BASE_URL + "/api/v1/financial-data"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(content().json("{\"ssn\": \"123-45-6789\"}"))
          .andRespond(
              withSuccess(
                  """
                  {
                    "monthlyIncome": "7000.00",
                    "monthlyExpenses": "3500.00",
                    "assets": "120000.00"
                  }
                  """,
                  MediaType.APPLICATION_JSON));

      FinancialData result = adapter.getFinancialData(LOAN_APP_ID);

      assertThat(result.monthlyIncome()).isEqualByComparingTo(new BigDecimal("7000.00"));
      assertThat(result.monthlyExpenses()).isEqualByComparingTo(new BigDecimal("3500.00"));
      assertThat(result.assets()).isEqualByComparingTo(new BigDecimal("120000.00"));
      loanAppServer.verify();
      financialDataServer.verify();
    }

    @Test
    @DisplayName(
        "The one where the borrower has no linked financial accounts"
            + " — the adapter throws RuntimeException so the workflow halts")
    void noLinkedAccountsThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      financialDataServer
          .expect(requestTo(FINANCIAL_DATA_BASE_URL + "/api/v1/financial-data"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> adapter.getFinancialData(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must propagate failures as RuntimeException"
          + " when the Financial Data API is unreachable or returns 5xx")
  class MustPropagateFailuresAsRuntimeException {

    @Test
    @DisplayName(
        "The one where the Financial Data API times out"
            + " — the adapter throws RuntimeException"
            + " so the assessment workflow halts and the application stays in ASSESSING status")
    void financialDataApiTimeoutThrowsRuntimeException() {
      loanAppServer
          .expect(requestTo(LOAN_APP_BASE_URL + "/api/v1/loan-applications/" + LOAN_APP_ID))
          .andRespond(withSuccess(LOAN_APP_RESPONSE, MediaType.APPLICATION_JSON));

      financialDataServer
          .expect(requestTo(FINANCIAL_DATA_BASE_URL + "/api/v1/financial-data"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(withException(new IOException("Connection timed out")));

      assertThatThrownBy(() -> adapter.getFinancialData(LOAN_APP_ID))
          .isInstanceOf(RuntimeException.class);
    }
  }
}
