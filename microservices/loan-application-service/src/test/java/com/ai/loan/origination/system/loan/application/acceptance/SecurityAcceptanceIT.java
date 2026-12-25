package com.ai.loan.origination.system.loan.application.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import dasniko.testcontainers.keycloak.KeycloakContainer;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Standalone acceptance tests for JWT security — do NOT extend {@link PostgresAcceptanceTest}
 * because that base class imports {@link TestSecurityConfig} which bypasses auth. This class
 * manages its own Postgres and Keycloak containers and exercises real JWT validation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Loan Application Service Security")
class SecurityAcceptanceIT {

  static final PostgreSQLContainer<?> POSTGRES;
  static final KeycloakContainer KEYCLOAK;

  static {
    POSTGRES = new PostgreSQLContainer<>("postgres:17").withReuse(true);
    POSTGRES.start();

    KEYCLOAK =
        new KeycloakContainer("quay.io/keycloak/keycloak:26.2")
            .withRealmImportFile("realm-export.json")
            .withReuse(true);
    KEYCLOAK.start();
  }

  @DynamicPropertySource
  static void registerContainers(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add(
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
        () ->
            KEYCLOAK.getAuthServerUrl() + "/realms/loan-origination/protocol/openid-connect/certs");
  }

  @Autowired MockMvcTester mvc;

  @Nested
  @DisplayName("Must reject unauthenticated requests")
  class MustRejectUnauthenticatedRequests {

    @Test
    @DisplayName("The one where a request without credentials is rejected with 401 Unauthorized")
    void unauthenticatedRequestIsRejected() {
      assertThat(
              mvc.post()
                  .uri("/api/v1/loan-applications")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      {
                        "fullName": "Bob Borrower",
                        "email": "bob@example.com",
                        "dateOfBirth": "1990-01-15",
                        "ssn": "123-45-6789",
                        "propertyId": "00000000-0000-0000-0000-000000000000",
                        "loanAmount": "200000.00"
                      }
                      """)
                  .exchange())
          .hasStatus(401);
    }
  }

  @Nested
  @DisplayName("Must reject status updates from borrowers")
  class MustRejectStatusUpdatesFromBorrowers {

    @Test
    @DisplayName(
        "The one where a borrower (role BORROWER) attempts to update an application status"
            + " to ASSESSING — 403 Forbidden returned")
    void borrowerCannotUpdateApplicationStatus() {
      String token = obtainToken("bob-borrower", "borrower123");

      assertThat(
              mvc.patch()
                  .uri("/api/v1/loan-applications/550e8400-e29b-41d4-a716-446655440000/status")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "status": "ASSESSING" }
                      """)
                  .exchange())
          .hasStatus(HttpStatus.FORBIDDEN);
    }
  }

  @Nested
  @DisplayName("Must allow requests with a valid JWT")
  class MustAllowRequestsWithValidJwt {

    @Test
    @DisplayName(
        "The one where bob-borrower's token grants access — confirmed by 503 (not 401) when"
            + " property-service is unreachable in test context")
    void borrowerWithValidTokenPassesAuthentication() {
      String token = obtainToken("bob-borrower", "borrower123");

      assertThat(
              mvc.post()
                  .uri("/api/v1/loan-applications")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      {
                        "fullName": "Bob Borrower",
                        "email": "bob@example.com",
                        "dateOfBirth": "1990-01-15",
                        "ssn": "123-45-6789",
                        "propertyId": "00000000-0000-0000-0000-000000000000",
                        "loanAmount": "200000.00"
                      }
                      """)
                  .exchange())
          .hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }
  }

  @Nested
  @DisplayName("Must restrict approve and deny transitions to the BANKER role only")
  class MustRestrictApproveAndDenyToBankerRole {

    private static final String FAKE_APP_ID = "550e8400-e29b-41d4-a716-446655440000";

    @Test
    @DisplayName(
        "The one where a user with BANKER role approves — accepted (security passes through"
            + " to domain, returning 404 for a non-existent application)")
    void bankerRoleCanApprove() {
      String token = obtainToken("carol-banker", "banker123");

      assertThat(
              mvc.patch()
                  .uri("/api/v1/loan-applications/" + FAKE_APP_ID + "/status")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "status": "APPROVED" }
                      """)
                  .exchange())
          .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("The one where a borrower attempts to approve — 403 Forbidden")
    void borrowerCannotApprove() {
      String token = obtainToken("bob-borrower", "borrower123");

      assertThat(
              mvc.patch()
                  .uri("/api/v1/loan-applications/" + FAKE_APP_ID + "/status")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "status": "APPROVED" }
                      """)
                  .exchange())
          .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("The one where the assessment-service account attempts to approve — 403 Forbidden")
    void assessmentServiceCannotApprove() {
      String token = obtainToken("assessment-service", "assessment123");

      assertThat(
              mvc.patch()
                  .uri("/api/v1/loan-applications/" + FAKE_APP_ID + "/status")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "status": "APPROVED" }
                      """)
                  .exchange())
          .hasStatus(HttpStatus.FORBIDDEN);
    }
  }

  private String obtainToken(String username, String password) {
    var body = new LinkedMultiValueMap<String, String>();
    body.add("grant_type", "password");
    body.add("client_id", "loan-origination-ui");
    body.add("username", username);
    body.add("password", password);

    var headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

    var response =
        new RestTemplate()
            .exchange(
                KEYCLOAK.getAuthServerUrl()
                    + "/realms/loan-origination/protocol/openid-connect/token",
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<Map<String, Object>>() {});

    Map<String, Object> responseBody =
        Objects.requireNonNull(response.getBody(), "Keycloak token response was null");
    return Objects.requireNonNull(
        (String) responseBody.get("access_token"), "access_token missing from Keycloak response");
  }
}
