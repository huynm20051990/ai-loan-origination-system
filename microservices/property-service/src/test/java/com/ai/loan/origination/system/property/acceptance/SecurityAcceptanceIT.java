package com.ai.loan.origination.system.property.acceptance;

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
@SpringBootTest(
    properties =
        "spring.autoconfigure.exclude="
            + "org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiTextEmbeddingAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.image.GoogleGenAiImageAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.image.GoogleGenAiImageConnectionAutoConfiguration")
@AutoConfigureMockMvc
@DisplayName("Property Service Security")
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
      assertThat(mvc.get().uri("/api/v1/sellers/{sellerId}/properties", "any-seller").exchange())
          .hasStatus(401);
    }

    @Test
    @DisplayName("The one where a request arrives without a JWT and receives 401 Unauthorized")
    void unauthenticatedSearchRequestIsRejectedWith401() {
      assertThat(
              mvc.post()
                  .uri("/api/v1/properties/search")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "query": "family home in Austin" }
                      """)
                  .exchange())
          .hasStatus(401);
    }
  }

  @Nested
  @DisplayName("Must restrict access to the BORROWER role only")
  class MustRestrictAccessToBorrowerRoleOnly {

    @Test
    @DisplayName("The one where a user with the SELLER role searches and receives 403 Forbidden")
    void sellerRoleSearchReceives403() {
      String token = obtainToken("alice-seller", "seller123");

      assertThat(
              mvc.post()
                  .uri("/api/v1/properties/search")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "query": "family home in Austin" }
                      """)
                  .exchange())
          .hasStatus(403);
    }

    @Test
    @DisplayName("The one where a user with the BANKER role searches and receives 403 Forbidden")
    void bankerRoleSearchReceives403() {
      String token = obtainToken("carol-banker", "banker123");

      assertThat(
              mvc.post()
                  .uri("/api/v1/properties/search")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      """
                      { "query": "family home in Austin" }
                      """)
                  .exchange())
          .hasStatus(403);
    }
  }

  @Nested
  @DisplayName("Must allow requests with a valid JWT")
  class MustAllowRequestsWithValidJwt {

    @Test
    @DisplayName(
        "The one where alice-seller's token grants access and the property list is returned")
    void sellerWithValidTokenCanListProperties() {
      String token = obtainToken("alice-seller", "seller123");

      assertThat(
              mvc.get()
                  .uri("/api/v1/sellers/{sellerId}/properties", "alice-seller")
                  .header("Authorization", "Bearer " + token)
                  .exchange())
          .hasStatus(200);
    }

    @Test
    @DisplayName(
        "The one where carol-banker's token grants access — confirmed by 404 (not 401) for a missing property")
    void bankerWithValidTokenIsAuthenticated() {
      String token = obtainToken("carol-banker", "banker123");

      assertThat(
              mvc.get()
                  .uri("/api/v1/properties/{id}", "00000000-0000-0000-0000-000000000000")
                  .header("Authorization", "Bearer " + token)
                  .exchange())
          .hasStatus(404);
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
