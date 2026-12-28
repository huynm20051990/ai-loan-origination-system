package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.IOException;
import java.util.Objects;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Intercepts outbound HTTP requests and injects a Keycloak service-account bearer token obtained
 * via the Resource Owner Password Credentials grant.
 */
class ServiceAccountTokenInterceptor implements ClientHttpRequestInterceptor {

  private final RestClient tokenClient;
  private final String clientId;
  private final String username;
  private final String password;

  ServiceAccountTokenInterceptor(
      String tokenUrl, String clientId, String username, String password) {
    this.tokenClient = RestClient.builder().baseUrl(tokenUrl).build();
    this.clientId = clientId;
    this.username = username;
    this.password = password;
  }

  @Override
  public ClientHttpResponse intercept(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    String token = fetchToken();
    request.getHeaders().setBearerAuth(token);
    return execution.execute(request, body);
  }

  private String fetchToken() {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("grant_type", "password");
    form.add("client_id", clientId);
    form.add("username", username);
    form.add("password", password);
    TokenResponse response =
        Objects.requireNonNull(
            tokenClient
                .post()
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class),
            "Keycloak token endpoint returned empty response");
    return response.accessToken();
  }

  /** Minimal projection of the Keycloak token response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record TokenResponse(@JsonProperty("access_token") String accessToken) {}
}
