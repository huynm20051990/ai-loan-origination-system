package com.ai.loan.origination.system.loan.application.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the Submit Loan Application feature. */
@SpringBootTest(classes = {TestPropertyLookupConfig.class, TestSecurityConfig.class})
@AutoConfigureMockMvc
@DisplayName("Submit Loan Application")
class SubmitLoanApplicationAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  @Nested
  @DisplayName(
      "Must accept a loan application when all required fields are provided and set status to"
          + " SUBMITTED")
  class AcceptApplicationWithAllRequiredFields {

    @Test
    @DisplayName(
        "The one where borrower submits all required and optional fields — application is saved"
            + " with status SUBMITTED and a UUID application number")
    void allFieldsProvided() {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "phone": "+1-555-234-5678",
                    "dateOfBirth": "1985-03-15",
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00",
                    "loanPurpose": "Purchase primary residence"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CREATED);
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.applicationNumber")
          .asInstanceOf(STRING)
          .matches("APP-\\d{4}-[0-9A-F]{6}");
      assertThat(result).bodyJson().extractingPath("$.ssn").isEqualTo("***-**-6789");
    }

    @Test
    @DisplayName("The one where phone and loanPurpose are omitted — application is still accepted")
    void optionalFieldsOmitted() {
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
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CREATED);
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
    }
  }

  @Nested
  @DisplayName("Must reject submission when any required field is missing")
  class RejectSubmissionWhenRequiredFieldMissing {

    @ParameterizedTest(name = "The one where {0} is missing — rejected with 400")
    @MethodSource(
        "com.ai.loan.origination.system.loan.application.acceptance"
            + ".SubmitLoanApplicationAcceptanceIT#missingRequiredFieldCases")
    void rejectsMissingRequiredField(String missingField, String requestBody) {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(requestBody)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }
  }

  @Nested
  @DisplayName("Must validate field formats")
  class ValidateFieldFormats {

    @ParameterizedTest(name = "The one where {0} is {1} — rejected with 400")
    @MethodSource(
        "com.ai.loan.origination.system.loan.application.acceptance"
            + ".SubmitLoanApplicationAcceptanceIT#invalidFieldFormatCases")
    void rejectsInvalidFieldFormat(String fieldName, String invalidValue, String requestBody) {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(requestBody)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }
  }

  @Nested
  @DisplayName("Must require borrower to be at least 18 years old at submission time")
  class RequireBorrowerToBeAtLeast18 {

    @Test
    @DisplayName(
        "The one where borrower turns exactly 18 today — application is accepted with status"
            + " SUBMITTED")
    void borrowerExactly18IsAccepted() {
      String dob = LocalDate.now(ZoneOffset.UTC).minusYears(18).toString();

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "dateOfBirth": "%s",
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """
                      .formatted(dob))
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CREATED);
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
    }

    @Test
    @DisplayName(
        "The one where borrower is 17 years old at submission time — rejected with 400 on"
            + " dateOfBirth")
    void borrowerUnder18IsRejected() {
      String dob = LocalDate.now(ZoneOffset.UTC).minusYears(18).plusDays(1).toString();

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "dateOfBirth": "%s",
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """
                      .formatted(dob))
              .exchange();

      assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }
  }

  @Nested
  @DisplayName("Must validate that the referenced property exists in the system")
  class ValidatePropertyExists {

    @Test
    @DisplayName(
        "The one where propertyId references an existing property — application is accepted with"
            + " status SUBMITTED")
    void existingPropertyIsAccepted() {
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
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CREATED);
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
    }

    @Test
    @DisplayName(
        "The one where propertyId does not match any property — submission is rejected with 404")
    void unknownPropertyIsRejected() {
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
                    "ssn": "123-45-6789",
                    "propertyId": "00000000-0000-0000-0000-000000000000",
                    "loanAmount": "350000.00"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }
  }

  @Nested
  @DisplayName(
      "Must reject submission if borrower already has an active application for the same property")
  class RejectDuplicateActiveApplication {

    @Test
    @DisplayName(
        "The one where borrower has a DENIED application for property X and submits a new one"
            + " — application is accepted")
    void borrowerWithDeniedApplicationIsAccepted() {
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
                    "ssn": "123-45-6789",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CREATED);
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
    }

    @Test
    @DisplayName(
        "The one where borrower has a SUBMITTED application for property X and submits another"
            + " — rejected with 409")
    void borrowerWithActiveApplicationIsRejected() {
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
                    "ssn": "999-99-9999",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "350000.00"
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.CONFLICT);
    }
  }

  static Stream<Arguments> missingRequiredFieldCases() {
    return Stream.of(
        Arguments.of(
            "fullName",
            """
            {
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "email",
            """
            {
              "fullName": "Jane Doe",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "dateOfBirth",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "ssn",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "propertyId",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "loanAmount",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851"
            }
            """));
  }

  static Stream<Arguments> invalidFieldFormatCases() {
    return Stream.of(
        Arguments.of(
            "email",
            "not-an-email",
            """
            {
              "fullName": "Jane Doe",
              "email": "not-an-email",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "ssn",
            "12345",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "12345",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "ssn",
            "123456789",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123456789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "350000.00"
            }
            """),
        Arguments.of(
            "loanAmount",
            "0.00",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "0.00"
            }
            """),
        Arguments.of(
            "loanAmount",
            "-100.00",
            """
            {
              "fullName": "Jane Doe",
              "email": "jane@example.com",
              "dateOfBirth": "1985-03-15",
              "ssn": "123-45-6789",
              "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "loanAmount": "-100.00"
            }
            """));
  }
}
