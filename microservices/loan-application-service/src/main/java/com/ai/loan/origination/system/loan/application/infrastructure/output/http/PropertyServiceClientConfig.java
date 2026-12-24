package com.ai.loan.origination.system.loan.application.infrastructure.output.http;

import com.ai.loan.origination.system.loan.application.application.port.output.PropertyLookupPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Wires the property-service HTTP client as a Spring bean. */
@Configuration
class PropertyServiceClientConfig {

  @Bean
  PropertyLookupPort propertyLookupPort(@Value("${services.property.base-url}") String baseUrl) {
    RestClient restClient =
        RestClient.builder()
            .baseUrl(baseUrl)
            .requestInterceptor(new BearerTokenPropagatingInterceptor())
            .build();
    return new PropertyLookupHttpAdapter(restClient);
  }
}
