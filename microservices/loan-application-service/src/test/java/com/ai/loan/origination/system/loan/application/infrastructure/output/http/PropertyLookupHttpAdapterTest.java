package com.ai.loan.origination.system.loan.application.infrastructure.output.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests for the property-service HTTP lookup adapter. */
@DisplayName("PropertyLookupHttpAdapter")
class PropertyLookupHttpAdapterTest {

  private static final String BASE_URL = "http://property-service";

  private MockRestServiceServer server;
  private PropertyLookupHttpAdapter adapter;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    adapter = new PropertyLookupHttpAdapter(builder.baseUrl(BASE_URL).build());
  }

  @Test
  @DisplayName("The one where the property exists — returns true")
  void returnsTrueWhenPropertyExists() {
    UUID propertyId = UUID.randomUUID();
    server
        .expect(requestTo(BASE_URL + "/api/v1/properties/" + propertyId))
        .andRespond(withSuccess());

    assertThat(adapter.exists(propertyId)).isTrue();
  }

  @Test
  @DisplayName("The one where the property does not exist — returns false")
  void returnsFalseWhenPropertyDoesNotExist() {
    UUID propertyId = UUID.randomUUID();
    server
        .expect(requestTo(BASE_URL + "/api/v1/properties/" + propertyId))
        .andRespond(withStatus(HttpStatus.NOT_FOUND));

    assertThat(adapter.exists(propertyId)).isFalse();
  }
}
