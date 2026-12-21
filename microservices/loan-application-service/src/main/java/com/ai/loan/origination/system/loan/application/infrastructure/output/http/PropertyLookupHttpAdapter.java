package com.ai.loan.origination.system.loan.application.infrastructure.output.http;

import com.ai.loan.origination.system.loan.application.application.port.output.PropertyLookupPort;
import java.util.UUID;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** HTTP adapter that checks property existence by calling property-service. */
class PropertyLookupHttpAdapter implements PropertyLookupPort {

  private final RestClient restClient;

  PropertyLookupHttpAdapter(RestClient restClient) {
    this.restClient = restClient;
  }

  @Override
  public boolean exists(UUID propertyId) {
    try {
      restClient.get().uri("/api/v1/properties/{id}", propertyId).retrieve().toBodilessEntity();
      return true;
    } catch (HttpClientErrorException.NotFound e) {
      return false;
    }
  }
}
