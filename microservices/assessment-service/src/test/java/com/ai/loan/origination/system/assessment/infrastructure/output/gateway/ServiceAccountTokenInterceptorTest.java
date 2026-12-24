package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Unit tests for ServiceAccountTokenInterceptor. */
@DisplayName("ServiceAccountTokenInterceptor")
class ServiceAccountTokenInterceptorTest {

  private static final String TOKEN_URL = "http://keycloak/token";
  private static final String CLIENT_ID = "loan-origination-ui";
  private static final String USERNAME = "carol-banker";
  private static final String PASSWORD = "banker123";

  private static final String TOKEN_RESPONSE =
      """
      {
        "access_token": "eyABCDEF",
        "expires_in": 300,
        "token_type": "Bearer"
      }
      """;

  @Nested
  @DisplayName("Must inject Bearer token on outbound requests")
  class MustInjectBearerToken {

    @Test
    @DisplayName(
        "The one where Keycloak returns a valid token"
            + " — the interceptor sets Authorization: Bearer on the outbound request")
    void fetchesTokenAndSetsBearerHeader() throws IOException {
      RestClient.Builder builder = RestClient.builder().baseUrl(TOKEN_URL);
      MockRestServiceServer tokenServer = MockRestServiceServer.bindTo(builder).build();
      tokenServer
          .expect(requestTo(TOKEN_URL))
          .andExpect(
              content()
                  .string(
                      org.hamcrest.Matchers.containsString(
                          "grant_type=password&client_id=" + CLIENT_ID)))
          .andRespond(withSuccess(TOKEN_RESPONSE, MediaType.APPLICATION_JSON));

      AtomicReference<String> capturedAuth = new AtomicReference<>();
      ServiceAccountTokenInterceptor interceptor =
          new ServiceAccountTokenInterceptor(builder.build(), CLIENT_ID, USERNAME, PASSWORD);

      HttpRequest request = new MockClientHttpRequest(HttpMethod.GET, "/test");
      interceptor.intercept(
          request,
          new byte[0],
          (req, body) -> {
            capturedAuth.set(req.getHeaders().getFirst("Authorization"));
            return new MockClientHttpResponse(new byte[0], 200);
          });

      assertThat(capturedAuth.get()).isEqualTo("Bearer eyABCDEF");
      tokenServer.verify();
    }
  }

  @Nested
  @DisplayName("Must cache the token to avoid repeated Keycloak calls")
  class MustCacheToken {

    @Test
    @DisplayName(
        "The one where the interceptor is called twice with a fresh token"
            + " — Keycloak is only called once (token is cached)")
    void cachedTokenIsReusedForSecondCall() throws IOException {
      RestClient.Builder builder = RestClient.builder().baseUrl(TOKEN_URL);
      MockRestServiceServer tokenServer = MockRestServiceServer.bindTo(builder).build();
      // Expect exactly one token fetch
      tokenServer
          .expect(requestTo(TOKEN_URL))
          .andRespond(withSuccess(TOKEN_RESPONSE, MediaType.APPLICATION_JSON));

      ServiceAccountTokenInterceptor interceptor =
          new ServiceAccountTokenInterceptor(builder.build(), CLIENT_ID, USERNAME, PASSWORD);

      ClientHttpRequestExecution noop = (req, body) -> new MockClientHttpResponse(new byte[0], 200);

      interceptor.intercept(new MockClientHttpRequest(HttpMethod.GET, "/first"), new byte[0], noop);
      interceptor.intercept(
          new MockClientHttpRequest(HttpMethod.GET, "/second"), new byte[0], noop);

      tokenServer.verify(); // asserts exactly one call was made
    }
  }

  @Nested
  @DisplayName("Must throw when Keycloak rejects the service account credentials")
  class MustThrowOnKeycloakError {

    @Test
    @DisplayName(
        "The one where Keycloak returns 401 — the interceptor throws HttpClientErrorException")
    void keycloakRejectsCredentials() {
      RestClient.Builder builder = RestClient.builder().baseUrl(TOKEN_URL);
      MockRestServiceServer tokenServer = MockRestServiceServer.bindTo(builder).build();
      tokenServer.expect(requestTo(TOKEN_URL)).andRespond(withUnauthorizedRequest());

      ServiceAccountTokenInterceptor interceptor =
          new ServiceAccountTokenInterceptor(builder.build(), CLIENT_ID, USERNAME, PASSWORD);

      assertThatThrownBy(
              () ->
                  interceptor.intercept(
                      new MockClientHttpRequest(HttpMethod.GET, "/test"),
                      new byte[0],
                      (req, body) -> new MockClientHttpResponse(new byte[0], 200)))
          .isInstanceOf(HttpClientErrorException.class);
    }
  }
}
