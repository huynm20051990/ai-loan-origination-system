package com.ai.loan.origination.system.loan.application.infrastructure.output.http;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Propagates the current request's Bearer JWT to outgoing {@code RestClient} calls so that
 * downstream services can authenticate the request.
 */
class BearerTokenPropagatingInterceptor implements ClientHttpRequestInterceptor {

  @Override
  public ClientHttpResponse intercept(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication instanceof JwtAuthenticationToken jwtAuth) {
      request.getHeaders().setBearerAuth(jwtAuth.getToken().getTokenValue());
    }
    return execution.execute(request, body);
  }
}
