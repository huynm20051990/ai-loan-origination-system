package com.ai.loan.origination.system.loan.application.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the Update Loan Application Status feature. */
@DisplayName("Update Loan Application Status")
class UpdateLoanApplicationStatusAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  private static final AtomicInteger SSN_COUNTER = new AtomicInteger(1);

  @Nested
  @DisplayName("Must only allow transitions defined in the workflow state machine")
  class StateTransitionsMustFollowWorkflow {

    @ParameterizedTest(name = "{0}")
    @MethodSource(
        "com.ai.loan.origination.system.loan.application.acceptance"
            + ".UpdateLoanApplicationStatusAcceptanceIT#transitionCases")
    void stateTransition(
        String description,
        List<String> setupRequestBodies,
        String actualRequestBody,
        HttpStatus expectedStatus) {

      String id = submitUniqueApplication();

      for (String setupBody : setupRequestBodies) {
        mvc.patch()
            .uri("/api/v1/loan-applications/" + id + "/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content(setupBody)
            .exchange();
      }

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(actualRequestBody)
              .exchange();

      assertThat(result).hasStatus(expectedStatus);
    }
  }

  @Nested
  @DisplayName("Must require a reason when transitioning to INELIGIBLE")
  class IneligibleRequiresReason {

    @Test
    @DisplayName(
        "The one where assessment-service transitions to INELIGIBLE with reason"
            + " — status updated and reason persisted")
    void ineligibleWithReasonIsAcceptedAndReasonPersisted() {
      String id = submitUniqueApplication();
      driveToAssessing(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "INELIGIBLE", "reason": "Debt-to-income ratio exceeds 50%" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.reason")
          .asString()
          .isEqualTo("Debt-to-income ratio exceeds 50%");
    }

    @Test
    @DisplayName(
        "The one where assessment-service transitions to INELIGIBLE with no reason"
            + " — rejected with 422")
    void ineligibleWithoutReasonIsRejected() {
      String id = submitUniqueApplication();
      driveToAssessing(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "INELIGIBLE" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
    }
  }

  @Nested
  @DisplayName("Must require a reason when transitioning to DENIED")
  class DeniedRequiresReason {

    @Test
    @DisplayName(
        "The one where a banker transitions to DENIED with reason"
            + " — status updated and reason persisted")
    void deniedWithReasonIsAcceptedAndReasonPersisted() {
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
      assertThat(result)
          .bodyJson()
          .extractingPath("$.reason")
          .asString()
          .isEqualTo("Incomplete collateral documentation");
    }

    @Test
    @DisplayName("The one where a banker transitions to DENIED with no reason — rejected with 422")
    void deniedWithoutReasonIsRejected() {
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
    }
  }

  @Nested
  @DisplayName("Must silently ignore the reason field for transitions that do not require it")
  class ReasonSilentlyIgnoredForOtherTransitions {

    @Test
    @DisplayName(
        "The one where SUBMITTED → ASSESSING includes a reason — transition accepted,"
            + " reason discarded")
    void extraReasonIsDiscardedOnNonRequiringTransition() {
      String id = submitUniqueApplication();

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "ASSESSING", "reason": "Starting review" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.reason").isNull();
    }
  }

  @Nested
  @DisplayName("Must return 404 when the application does not exist")
  class ApplicationNotFound {

    @Test
    @DisplayName(
        "The one where a status update is requested for an id that does not exist"
            + " — 404 Not Found with the id in the message")
    void returnsNotFoundForUnknownId() {
      String unknownId = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + unknownId + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "ASSESSING" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
      assertThat(result).bodyJson().extractingPath("$.message").asString().contains(unknownId);
    }
  }

  @Nested
  @DisplayName(
      "Must return a consistent response envelope with borrowerProfile populated only for"
          + " SUBMITTED → ASSESSING")
  class BorrowerProfilePopulatedOnlyForSubmittedToAssessing {

    @Test
    @DisplayName(
        "The one where assessment-service transitions a SUBMITTED application to ASSESSING"
            + " — response includes borrowerProfile with fullName, email, phone, dateOfBirth,"
            + " raw SSN, propertyId, loanAmount, loanPurpose")
    void submittedToAssessingIncludesBorrowerProfile() {
      int n = SSN_COUNTER.getAndIncrement();
      String ssn = String.format("%03d-%02d-%04d", 200 + (n / 100), 10 + (n % 90), 1000 + n);

      MvcTestResult submitResult =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "phone": "+1-555-123-4567",
                    "dateOfBirth": "1985-03-15",
                    "ssn": "%s",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00",
                    "loanPurpose": "Purchase primary residence"
                  }
                  """
                      .formatted(ssn))
              .exchange();

      assertThat(submitResult).hasStatus(HttpStatus.CREATED);
      String id = idFrom(submitResult);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "ASSESSING" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.fullName")
          .asString()
          .isEqualTo("Jane Doe");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.email")
          .asString()
          .isEqualTo("jane@example.com");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.phone")
          .asString()
          .isEqualTo("+1-555-123-4567");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.dateOfBirth")
          .asString()
          .isEqualTo("1985-03-15");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.ssn")
          .asString()
          .isEqualTo(ssn);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.propertyId")
          .asString()
          .isEqualTo("d290f1ee-6c54-4b01-90e6-d701748f0851");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.loanAmount")
          .convertTo(InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("350000.00");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.borrowerProfile.loanPurpose")
          .asString()
          .isEqualTo("Purchase primary residence");
    }

    @Test
    @DisplayName(
        "The one where any other transition is made (ASSESSING → INELIGIBLE)"
            + " — borrowerProfile is null in the response")
    void nonSubmittedToAssessingTransitionHasNullBorrowerProfile() {
      String id = submitUniqueApplication();
      driveToAssessing(id);

      MvcTestResult result =
          mvc.patch()
              .uri("/api/v1/loan-applications/" + id + "/status")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "status": "INELIGIBLE", "reason": "DTI exceeds 50%" }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.borrowerProfile").isNull();
    }
  }

  // ---------------------------------------------------------------------------
  // Test data
  // ---------------------------------------------------------------------------

  static Stream<Arguments> transitionCases() {
    return Stream.of(
        Arguments.of(
            "The one where SUBMITTED → ASSESSING is accepted",
            List.of(),
            """
            { "status": "ASSESSING" }
            """,
            HttpStatus.OK),
        Arguments.of(
            "The one where ASSESSING → PENDING_APPROVAL is accepted",
            List.of(
                """
            { "status": "ASSESSING" }
            """),
            """
            { "status": "PENDING_APPROVAL" }
            """,
            HttpStatus.OK),
        Arguments.of(
            "The one where ASSESSING → INELIGIBLE with reason is accepted",
            List.of(
                """
            { "status": "ASSESSING" }
            """),
            """
            { "status": "INELIGIBLE", "reason": "DTI exceeds 50%" }
            """,
            HttpStatus.OK),
        Arguments.of(
            "The one where PENDING_APPROVAL → APPROVED is accepted",
            List.of(
                """
                { "status": "ASSESSING" }
                """,
                """
                { "status": "PENDING_APPROVAL" }
                """),
            """
            { "status": "APPROVED" }
            """,
            HttpStatus.OK),
        Arguments.of(
            "The one where PENDING_APPROVAL → DENIED with reason is accepted",
            List.of(
                """
                { "status": "ASSESSING" }
                """,
                """
                { "status": "PENDING_APPROVAL" }
                """),
            """
            { "status": "DENIED", "reason": "Incomplete collateral documentation" }
            """,
            HttpStatus.OK),
        Arguments.of(
            "The one where SUBMITTED → APPROVED is rejected — invalid transition",
            List.of(),
            """
            { "status": "APPROVED" }
            """,
            HttpStatus.UNPROCESSABLE_ENTITY),
        Arguments.of(
            "The one where APPROVED → ASSESSING is rejected — invalid transition",
            List.of(
                """
                { "status": "ASSESSING" }
                """,
                """
                { "status": "PENDING_APPROVAL" }
                """,
                """
                { "status": "APPROVED" }
                """),
            """
            { "status": "ASSESSING" }
            """,
            HttpStatus.UNPROCESSABLE_ENTITY),
        Arguments.of(
            "The one where INELIGIBLE → PENDING_APPROVAL is rejected — terminal status",
            List.of(
                """
                { "status": "ASSESSING" }
                """,
                """
                { "status": "INELIGIBLE", "reason": "DTI exceeds 50%" }
                """),
            """
            { "status": "PENDING_APPROVAL" }
            """,
            HttpStatus.UNPROCESSABLE_ENTITY));
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  private String submitUniqueApplication() {
    int n = SSN_COUNTER.getAndIncrement();
    String ssn = String.format("%03d-%02d-%04d", 200 + (n / 100), 10 + (n % 90), 1000 + n);

    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/loan-applications")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "fullName": "Jane Doe",
                  "email": "jane@example.com",
                  "dateOfBirth": "1985-03-15",
                  "ssn": "%s",
                  "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                  "loanAmount": "350000.00"
                }
                """
                    .formatted(ssn))
            .exchange();

    assertThat(result).hasStatus(HttpStatus.CREATED);
    return idFrom(result);
  }

  /** Drives an application to ASSESSING state. */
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

  /** Drives an application to PENDING_APPROVAL state. */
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
