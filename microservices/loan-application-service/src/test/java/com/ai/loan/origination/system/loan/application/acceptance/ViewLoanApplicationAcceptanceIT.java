package com.ai.loan.origination.system.loan.application.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the View Loan Application feature. */
@SpringBootTest(classes = {TestPropertyLookupConfig.class, TestSecurityConfig.class})
@AutoConfigureMockMvc
@DisplayName("View Loan Application")
class ViewLoanApplicationAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  @Nested
  @DisplayName(
      "Must return the full application detail when the borrower views their own application by id")
  class ReturnFullApplicationDetail {

    @Test
    @DisplayName(
        "The one where borrower requests GET /api/v1/loan-applications/{id} for an application"
            + " they own — response includes all fields with SSN masked")
    void returnsFullDetailForOwnApplication() {
      String submittedId =
          submitAndExtractId(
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
          """);

      MvcTestResult result =
          mvc.get()
              .uri("/api/v1/loan-applications/" + submittedId)
              .accept(MediaType.APPLICATION_JSON)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.id").isEqualTo(submittedId);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.applicationNumber")
          .asInstanceOf(STRING)
          .matches("APP-\\d{4}-[0-9A-F]{6}");
      assertThat(result).bodyJson().extractingPath("$.fullName").isEqualTo("Jane Doe");
      assertThat(result).bodyJson().extractingPath("$.email").isEqualTo("jane@example.com");
      assertThat(result).bodyJson().extractingPath("$.phone").isEqualTo("+1-555-234-5678");
      assertThat(result).bodyJson().extractingPath("$.dateOfBirth").isEqualTo("1985-03-15");
      assertThat(result).bodyJson().extractingPath("$.ssn").isEqualTo("***-**-6789");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.propertyId")
          .isEqualTo("d290f1ee-6c54-4b01-90e6-d701748f0851");
      assertThat(result).bodyJson().extractingPath("$.loanAmount").isEqualTo("350000.00");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.loanPurpose")
          .isEqualTo("Purchase primary residence");
      assertThat(result).bodyJson().extractingPath("$.status.value").isEqualTo("SUBMITTED");
      assertThat(result).bodyJson().extractingPath("$.status.displayName").isEqualTo("Submitted");
      assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
    }

    @Test
    @DisplayName(
        "The one where phone and loanPurpose were not provided at submission — they appear as"
            + " null in the response, all other fields are present")
    void returnsNullForAbsentOptionalFields() {
      String submittedId =
          submitAndExtractId(
              """
          {
            "fullName": "Jane Doe",
            "email": "jane@example.com",
            "dateOfBirth": "1985-03-15",
            "ssn": "123-45-6780",
            "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
            "loanAmount": "200000.00"
          }
          """);

      MvcTestResult result =
          mvc.get()
              .uri("/api/v1/loan-applications/" + submittedId)
              .accept(MediaType.APPLICATION_JSON)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.id").isEqualTo(submittedId);
      assertThat(result).bodyJson().extractingPath("$.phone").isNull();
      assertThat(result).bodyJson().extractingPath("$.loanPurpose").isNull();
      assertThat(result).bodyJson().extractingPath("$.fullName").isEqualTo("Jane Doe");
      assertThat(result).bodyJson().extractingPath("$.ssn").isEqualTo("***-**-6780");
    }
  }

  @Nested
  @DisplayName("Must deny access when a borrower attempts to view another borrower's application")
  class DenyAccessForOtherBorrower {

    @Test
    @DisplayName(
        "The one where borrower A submits an application and borrower B requests it by id"
            + " — response is 403 Forbidden")
    void returns403WhenBorrowerDoesNotOwnApplication() {
      MvcTestResult submitResult =
          mvc.post()
              .uri("/api/v1/loan-applications")
              .with(jwt().jwt(b -> b.subject("borrower-a-id")))
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "dateOfBirth": "1985-03-15",
                    "ssn": "111-22-3333",
                    "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    "loanAmount": "250000.00"
                  }
                  """)
              .exchange();

      assertThat(submitResult).hasStatus(HttpStatus.CREATED);
      String submittedId;
      try {
        String body = submitResult.getMvcResult().getResponse().getContentAsString();
        submittedId = com.jayway.jsonpath.JsonPath.read(body, "$.id");
      } catch (Exception e) {
        throw new RuntimeException("Failed to extract id from submit response", e);
      }

      MvcTestResult result =
          mvc.get()
              .uri("/api/v1/loan-applications/" + submittedId)
              .with(jwt().jwt(b -> b.subject("borrower-b-id")))
              .accept(MediaType.APPLICATION_JSON)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
    }
  }

  @Nested
  @DisplayName("Must always mask the SSN in the response — only the last 4 digits shown")
  class AlwaysMaskSsn {

    @Test
    @DisplayName("The one where the stored SSN is 123-45-6789 — the response returns ***-**-6789")
    void ssnIsMaskedInGetResponse() {
      String submittedId =
          submitAndExtractId(
              """
              {
                "fullName": "Jane Doe",
                "email": "jane@example.com",
                "dateOfBirth": "1985-03-15",
                "ssn": "123-45-6789",
                "propertyId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                "loanAmount": "350000.00"
              }
              """);

      MvcTestResult result =
          mvc.get()
              .uri("/api/v1/loan-applications/" + submittedId)
              .accept(MediaType.APPLICATION_JSON)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.OK);
      assertThat(result).bodyJson().extractingPath("$.ssn").isEqualTo("***-**-6789");
    }
  }

  @Nested
  @DisplayName("Must return 404 when no application exists with the given id")
  class ReturnNotFound {

    @Test
    @DisplayName(
        "The one where the id does not match any application — response is 404 with error message")
    void returns404ForUnknownId() {
      String unknownId = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";

      MvcTestResult result =
          mvc.get()
              .uri("/api/v1/loan-applications/" + unknownId)
              .accept(MediaType.APPLICATION_JSON)
              .exchange();

      assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
      assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(404);
      assertThat(result).bodyJson().extractingPath("$.error").isEqualTo("Not Found");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.message")
          .isEqualTo("Loan application " + unknownId + " not found");
    }
  }

  private String submitAndExtractId(String requestBody) {
    MvcTestResult submitResult =
        mvc.post()
            .uri("/api/v1/loan-applications")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody)
            .exchange();

    assertThat(submitResult).hasStatus(HttpStatus.CREATED);
    try {
      String body = submitResult.getMvcResult().getResponse().getContentAsString();
      return com.jayway.jsonpath.JsonPath.read(body, "$.id");
    } catch (Exception e) {
      throw new RuntimeException("Failed to extract id from submit response", e);
    }
  }
}
