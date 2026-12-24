package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Fetches and caches a service-account token (password-grant) from Keycloak, and injects it as a
 * Bearer token on outbound requests. Used when the assessment service acts as a system actor (e.g.
 * transitioning loan-application status), rather than forwarding the end-user's JWT.
 *
 * <p>The token is refreshed automatically 30 seconds before it expires.
 */
class ServiceAccountTokenInterceptor implements ClientHttpRequestInterceptor {

  private final RestClient tokenClient;
  private final String username;
  private final String password;
  private final String clientId;

  private volatile String cachedToken = "";
  private volatile Instant tokenExpiry = Instant.EPOCH;

  ServiceAccountTokenInterceptor(
      RestClient tokenClient, String clientId, String username, String password) {
    this.tokenClient = tokenClient;
    this.clientId = clientId;
    this.username = username;
    this.password = password;
  }

  @Override
  public ClientHttpResponse intercept(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    request.getHeaders().setBearerAuth(getToken());
    return execution.execute(request, body);
  }

  private synchronized String getToken() {
    if (cachedToken.isEmpty() || Instant.now().isAfter(tokenExpiry.minusSeconds(30))) {
      cachedToken = fetchToken();
    }
    return cachedToken;
  }

  private String fetchToken() {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("grant_type", "password");
    form.add("client_id", clientId);
    form.add("username", username);
    form.add("password", password);

    Map<?, ?> response =
        tokenClient
            .post()
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(Map.class);

    if (response == null) {
      throw new IllegalStateException("Empty response from Keycloak token endpoint");
    }
    Object token = response.get("access_token");
    if (!(token instanceof String accessToken)) {
      throw new IllegalStateException("Missing access_token in Keycloak response");
    }
    Object expiresIn = response.get("expires_in");
    if (expiresIn instanceof Number n) {
      tokenExpiry = Instant.now().plusSeconds(n.longValue());
    }
    return accessToken;
  }
}
