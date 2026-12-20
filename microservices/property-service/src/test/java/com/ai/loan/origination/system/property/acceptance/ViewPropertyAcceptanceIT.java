package com.ai.loan.origination.system.property.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the View Real Estate Property feature (US-PROP-004). */
@Import(TestSecurityConfig.class)
@DisplayName("View Real Estate Property")
class ViewPropertyAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  private String addProperty() {
    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "sellerId": "seller-view-001",
                  "address": {
                    "street": "42 Oak Avenue",
                    "city": "Springfield",
                    "state": "IL",
                    "zip": "62701",
                    "country": "US"
                  },
                  "propertyType": "SINGLE_FAMILY",
                  "usage": "PRIMARY_RESIDENCE",
                  "yearBuilt": 1998,
                  "askingPrice": "450000.00",
                  "ownershipStatus": "FREE_AND_CLEAR",
                  "bedrooms": 3,
                  "bathrooms": 2,
                  "squareFootage": "1850.00",
                  "description": "Well-maintained ranch on a quiet street."
                }
                """)
            .exchange();
    assertThat(result).hasStatus(201);
    return JsonPath.read(
        new String(
            result.getMvcResult().getResponse().getContentAsByteArray(),
            java.nio.charset.StandardCharsets.UTF_8),
        "$.propertyId");
  }

  @Nested
  @DisplayName("Must return all property fields when a valid property ID is provided")
  class MustReturnAllPropertyFieldsWhenValidPropertyIdIsProvided {

    @Test
    @DisplayName(
        "The one where a seller requests a property by ID and receives all fields: id, sellerId,"
            + " address (street, city, state, ZIP, country), property type, usage, year built,"
            + " asking price, ownership status, bedrooms, bathrooms, square footage, description,"
            + " and created date")
    void sellerReceivesAllFieldsForExistingProperty() {
      String propertyId = addProperty();

      MvcTestResult result = mvc.get().uri("/api/v1/properties/{id}", propertyId).exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$.propertyId").asString().isEqualTo(propertyId);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.sellerId")
          .asString()
          .isEqualTo("seller-view-001");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.address.street")
          .asString()
          .isEqualTo("42 Oak Avenue");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.address.city")
          .asString()
          .isEqualTo("Springfield");
      assertThat(result).bodyJson().extractingPath("$.address.state").asString().isEqualTo("IL");
      assertThat(result).bodyJson().extractingPath("$.address.zip").asString().isEqualTo("62701");
      assertThat(result).bodyJson().extractingPath("$.address.country").asString().isEqualTo("US");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.propertyType")
          .asString()
          .isEqualTo("SINGLE_FAMILY");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.usage")
          .asString()
          .isEqualTo("PRIMARY_RESIDENCE");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.yearBuilt")
          .convertTo(Integer.class)
          .isEqualTo(1998);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.askingPrice")
          .convertTo(BIG_DECIMAL)
          .isEqualByComparingTo("450000.00");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.ownershipStatus")
          .asString()
          .isEqualTo("FREE_AND_CLEAR");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.bedrooms")
          .convertTo(Integer.class)
          .isEqualTo(3);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.bathrooms")
          .convertTo(Integer.class)
          .isEqualTo(2);
      assertThat(result)
          .bodyJson()
          .extractingPath("$.squareFootage")
          .convertTo(BIG_DECIMAL)
          .isEqualByComparingTo("1850.00");
      assertThat(result)
          .bodyJson()
          .extractingPath("$.description")
          .asString()
          .isEqualTo("Well-maintained ranch on a quiet street.");
      assertThat(result).bodyJson().extractingPath("$.createdAt").asString().isNotBlank();
    }
  }

  @Nested
  @DisplayName("Must return 404 when the property does not exist")
  class MustReturn404WhenThePropertyDoesNotExist {

    @Test
    @DisplayName(
        "The one where a seller requests a non-existent property ID and receives a 404 response")
    void nonExistentPropertyReturns404() {
      String nonExistentId = "00000000-0000-0000-0000-000000000000";

      MvcTestResult result = mvc.get().uri("/api/v1/properties/{id}", nonExistentId).exchange();

      assertThat(result).hasStatus(404);
    }

    @Test
    @DisplayName(
        "The one where a valid property ID is provided and the property is returned with 200 OK")
    void existingPropertyReturns200() {
      String propertyId = addProperty();

      MvcTestResult result = mvc.get().uri("/api/v1/properties/{id}", propertyId).exchange();

      assertThat(result).hasStatusOk();
    }
  }
}
