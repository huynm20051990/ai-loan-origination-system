package com.ai.loan.origination.system.loan.application.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the Approve Loan Application feature. */
@DisplayName("Approve Loan Application")
class ApproveLoanApplicationAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  private static final AtomicInteger SSN_COUNTER = new AtomicInteger(1);

  @Nested
  @DisplayName("Must allow a banker to approve a PENDING_APPROVAL application")
  class BankerApprovesApplicationInPendingApproval {

    @Test
    @DisplayName(
        "The one where a banker approves application in PENDING_APPROVAL"
            + " — status becomes APPROVED, borrowerProfile is null")
    void bankerApprovesApplicationInPendingApproval() {
      String id = submitUniqueApplication();
      driveToPendingApproval(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "APPROVED" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.id").asString().isNotBlank();
      assertThat(result).bodyJson().extractingPath("$.applicationNumber").asString().isNotBlank();
      assertThat(result)
          .bodyJson()
          .extractingPath("$.status.value")
          .asString()
          .isEqualTo("APPROVED");
      assertThat(result).bodyJson().extractingPath("$.reason").isNull();
      assertThat(result).bodyJson().extractingPath("$.createdAt").asString().isNotBlank();
      assertThat(result).bodyJson().extractingPath("$.borrowerProfile").isNull();
    }

    @Test
    @DisplayName(
        "The one where a banker tries to approve an application in ASSESSING"
            + " — rejected with 422 (invalid transition)")
    void bankerCannotApproveApplicationNotInPendingApproval() {
      String id = submitUniqueApplication();
      driveToAssessing(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "APPROVED" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
    }
  }

  @Nested
  @DisplayName("Must allow a banker to deny a PENDING_APPROVAL application with a required reason")
  class BankerDeniesApplicationInPendingApprovalWithRequiredReason {

    @Test
    @DisplayName(
        "The one where a banker denies with reason \"Incomplete collateral documentation\""
            + " — status becomes DENIED, reason persisted in response")
    void bankerDeniesApplicationWithReason() {
      String id = submitUniqueApplication();
      driveToPendingApproval(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "DENIED", "reason": "Incomplete collateral documentation" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.status.value").asString().isEqualTo("DENIED");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.reason")
          .asString()
          .isEqualTo("Incomplete collateral documentation");
      assertThat(result).bodyJson().extractingPath("$.borrowerProfile").isNull();
    }

    @Test
    @DisplayName("The one where a banker denies without providing a reason — rejected with 422")
    void bankerCannotDenyApplicationWithoutReason() {
      String id = submitUniqueApplication();
      driveToPendingApproval(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "DENIED" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.message")
          .asString()
          .isEqualTo("reason is required when transitioning to DENIED");
    }
  }

  @Nested
  @DisplayName("Must silently discard the reason field when approving")
  class MustSilentlyDiscardReasonWhenApproving {

    @Test
    @DisplayName(
        "The one where a banker approves with reason \"Strong credit profile\""
            + " — transition accepted, reason discarded and not stored")
    void approveWithReasonDiscards() {
      String id = submitUniqueApplication();
      driveToPendingApproval(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "APPROVED", "reason": "Strong credit profile" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.status.value")
          .asString()
          .isEqualTo("APPROVED");
      assertThat(result).bodyJson().extractingPath("$.reason").isNull();
    }
  }

  @Nested
  @DisplayName("Must return 404 when the application does not exist")
  class MustReturn404WhenApplicationDoesNotExist {

    @Test
    @DisplayName(
        "The one where a banker tries to approve application id"
            + " aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee which does not exist — 404 returned")
    void approveNonExistentApplicationReturns404() {
      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "APPROVED" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.message")
          .asString()
          .isEqualTo("Loan application aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee not found");
    }
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  private String submitUniqueApplication() {
    int n = SSN_COUNTER.getAndIncrement();
    String ssn = String.format("%03d-%02d-%04d", 400 + (n / 100), 20 + (n % 70), 3000 + n);

    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/loan-applications")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "fullName": "John Smith",
                  "email": "john@example.com",
                  "dateOfBirth": "1980-05-20",
                  "ssn": "%s",
                  "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                  "loanAmount": "250000.00"
                }
                """
                    .formatted(ssn))
            .exchange();

    assertThat(result).hasStatus(HttpStatus.CREATED);
    return idFrom(result);
  }

  private void driveToAssessing(String id) {
    mvc.patch()
        .uri("/api/v1/loan-applications/" + id + "/status")
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            { "status": "ASSESSING" }
            """)
        .exchange();
  }

  private void driveToPendingApproval(String id) {
    driveToAssessing(id);
    mvc.patch()
        .uri("/api/v1/loan-applications/" + id + "/status")
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            { "status": "PENDING_APPROVAL" }
            """)
        .exchange();
  }

  private static String idFrom(MvcTestResult result) {
    try {
      String body = result.getMvcResult().getResponse().getContentAsString();
      return JsonPath.read(body, "$.id");
    } catch (Exception e) {
      throw new RuntimeException("Failed to extract id from response", e);
    }
  }
}
