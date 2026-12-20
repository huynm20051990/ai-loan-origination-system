package com.ai.loan.origination.system.property.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for the Delete Real Estate Property feature (US-PROP-003). */
@Import(TestSecurityConfig.class)
@DisplayName("Delete Real Estate Property")
class DeletePropertyAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;

  private String addProperty() {
    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "sellerId": "seller-delete-001",
                  "address": {
                    "street": "99 Elm Street",
                    "city": "Springfield",
                    "state": "IL",
                    "zip": "62701",
                    "country": "US"
                  },
                  "propertyType": "SINGLE_FAMILY",
                  "usage": "PRIMARY_RESIDENCE",
                  "yearBuilt": 2000,
                  "askingPrice": "300000.00",
                  "ownershipStatus": "FREE_AND_CLEAR",
                  "bedrooms": 3,
                  "bathrooms": 2,
                  "squareFootage": "1500.00",
                  "description": "A solid family home."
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
  @DisplayName("Must return 404 when the property does not exist")
  class MustReturn404WhenPropertyDoesNotExist {

    @Test
    @DisplayName(
        "The one where a seller requests deletion of a non-existent property ID and receives a 404 response")
    void deletingNonExistentPropertyReturns404() {
      String nonExistentId = "00000000-0000-0000-0000-000000000000";

      MvcTestResult result = mvc.delete().uri("/api/v1/properties/{id}", nonExistentId).exchange();

      assertThat(result).hasStatus(404);
    }
  }

  @Nested
  @DisplayName("Must permanently remove the property when deleted")
  class MustPermanentlyRemovePropertyWhenDeleted {

    @Test
    @DisplayName(
        "The one where a seller deletes their own property and it is no longer retrievable from the system")
    void deletedPropertyIsNoLongerRetrievable() {
      String propertyId = addProperty();
      assertThat(propertyId).isNotBlank();

      MvcTestResult deleteResult =
          mvc.delete().uri("/api/v1/properties/{id}", propertyId).exchange();

      assertThat(deleteResult).hasStatus(204);

      MvcTestResult getResult = mvc.get().uri("/api/v1/properties/{id}", propertyId).exchange();

      assertThat(getResult).hasStatus(404);
    }

    @Test
    @DisplayName(
        "The one where a valid property ID is provided and the deletion succeeds with 204 No Content")
    void deletionOfExistingPropertyReturns204() {
      String propertyId = addProperty();
      assertThat(propertyId).isNotBlank();

      MvcTestResult result = mvc.delete().uri("/api/v1/properties/{id}", propertyId).exchange();

      assertThat(result).hasStatus(204);
    }
  }
}
