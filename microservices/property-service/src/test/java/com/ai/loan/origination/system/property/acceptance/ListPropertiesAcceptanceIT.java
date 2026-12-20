package com.ai.loan.origination.system.property.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the List Real Estate Properties feature (US-PROP-005). */
@Import(TestSecurityConfig.class)
@DisplayName("List Real Estate Properties")
class ListPropertiesAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  private void addProperty(String sellerId, String street, String askingPrice) {
    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "sellerId": "%s",
                  "address": {
                    "street": "%s",
                    "city": "Springfield",
                    "state": "IL",
                    "zip": "62701",
                    "country": "US"
                  },
                  "propertyType": "SINGLE_FAMILY",
                  "usage": "PRIMARY_RESIDENCE",
                  "yearBuilt": 1998,
                  "askingPrice": "%s",
                  "ownershipStatus": "FREE_AND_CLEAR",
                  "bedrooms": 3,
                  "bathrooms": 2,
                  "squareFootage": "1850.00",
                  "description": "A well-maintained property."
                }
                """
                    .formatted(sellerId, street, askingPrice))
            .exchange();
    assertThat(result).hasStatus(201);
  }

  @Nested
  @DisplayName("Must return all properties belonging to the seller")
  class MustReturnAllPropertiesBelongingToTheSeller {

    @Test
    @DisplayName(
        "The one where a seller with two listed properties requests their list and receives both"
            + " properties with all fields")
    void sellerWithTwoPropertiesReceivesBoth() {
      String sellerId = "seller-list-001";
      addProperty(sellerId, "10 Elm Street", "450000.00");
      addProperty(sellerId, "20 Oak Avenue", "320000.00");

      MvcTestResult result =
          mvc.get().uri("/api/v1/sellers/{sellerId}/properties", sellerId).exchange();

      assertThat(result).hasStatusOk();
      assertThat(result)
          .bodyJson()
          .extractingPath("$.length()")
          .convertTo(Integer.class)
          .isEqualTo(2);
      assertThat(result).bodyJson().extractingPath("$[0].sellerId").asString().isEqualTo(sellerId);
      assertThat(result).bodyJson().extractingPath("$[0].propertyId").asString().isNotBlank();
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].address.city")
          .asString()
          .isEqualTo("Springfield");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].propertyType")
          .asString()
          .isEqualTo("SINGLE_FAMILY");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].usage")
          .asString()
          .isEqualTo("PRIMARY_RESIDENCE");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].yearBuilt")
          .convertTo(Integer.class)
          .isEqualTo(1998);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].askingPrice")
          .convertTo(BIG_DECIMAL)
          .isGreaterThan(java.math.BigDecimal.ZERO);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].ownershipStatus")
          .asString()
          .isEqualTo("FREE_AND_CLEAR");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].bedrooms")
          .convertTo(Integer.class)
          .isEqualTo(3);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].bathrooms")
          .convertTo(Integer.class)
          .isEqualTo(2);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].squareFootage")
          .convertTo(BIG_DECIMAL)
          .isEqualByComparingTo("1850.00");
      assertThat(result).bodyJson().extractingPath("$[0].description").asString().isNotBlank();
      assertThat(result).bodyJson().extractingPath("$[0].createdAt").asString().isNotBlank();
      assertThat(result).bodyJson().extractingPath("$[1].sellerId").asString().isEqualTo(sellerId);
    }

    @Test
    @DisplayName(
        "The one where a seller with no listed properties requests their list and receives an"
            + " empty list (not an error)")
    void sellerWithNoPropertiesReceivesEmptyList() {
      MvcTestResult result =
          mvc.get().uri("/api/v1/sellers/{sellerId}/properties", "seller-list-empty").exchange();

      assertThat(result).hasStatusOk();
      assertThat(result)
          .bodyJson()
          .extractingPath("$.length()")
          .convertTo(Integer.class)
          .isEqualTo(0);
    }
  }
}
