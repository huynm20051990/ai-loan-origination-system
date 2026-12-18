package com.ai.loan.origination.system.property.acceptance;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Update Real Estate Property")
class UpdatePropertyAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    private String createProperty(String sellerId, String askingPrice) {
        MvcTestResult result = mvc.post().uri("/api/v1/properties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "sellerId": "%s",
                          "address": {
                            "street": "123 Maple Street",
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
                          "description": "Well-maintained ranch on a quiet street."
                        }
                        """.formatted(sellerId, askingPrice))
                .exchange();

        assertThat(result).hasStatus(201);
        return new String(result.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8)
                .replaceAll(".*\"propertyId\":\"([^\"]+)\".*", "$1");
    }

    private MvcTestResult putUpdate(String propertyId, String sellerId, String askingPrice) {
        return mvc.put().uri("/api/v1/properties/{propertyId}", propertyId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Seller-Id", sellerId)
                .content("""
                        {
                          "address": {
                            "street": "123 Maple Street",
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
                          "description": "Updated: freshly renovated ranch on a quiet street."
                        }
                        """.formatted(askingPrice))
                .exchange();
    }

    @Nested
    @DisplayName("Must apply the same field validation as add-property")
    class MustApplySameFieldValidationAsAddProperty {

        @ParameterizedTest(name = "The one where {0} — rejected with 400")
        @MethodSource("invalidUpdateBodies")
        void rejectsInvalidField(String caseDescription, String requestBody) {
            String sellerId = "seller-val-" + caseDescription.replaceAll("[^a-zA-Z0-9]", "-");
            String propertyId = createProperty(sellerId, "450000.00");

            MvcTestResult result = mvc.put().uri("/api/v1/properties/{propertyId}", propertyId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Seller-Id", sellerId)
                    .content(requestBody)
                    .exchange();

            assertThat(result).hasStatus(400);
        }

        static Stream<Arguments> invalidUpdateBodies() {
            return Stream.of(
                    Arguments.of("asking price $0.00",       body("0.00",       1998, "SINGLE_FAMILY", "Valid description.")),
                    Arguments.of("asking price -$10,000.00", body("-10000.00",   1998, "SINGLE_FAMILY", "Valid description.")),
                    Arguments.of("year built 2027",          body("450000.00",   2027, "SINGLE_FAMILY", "Valid description.")),
                    Arguments.of("property type Houseboat",  body("450000.00",   1998, "HOUSEBOAT",     "Valid description.")),
                    Arguments.of("description blank",        body("450000.00",   1998, "SINGLE_FAMILY", ""))
            );
        }

        private static String body(String askingPrice, int yearBuilt, String propertyType, String description) {
            return """
                    {
                      "address": {
                        "street": "123 Maple Street",
                        "city": "Springfield",
                        "state": "IL",
                        "zip": "62701",
                        "country": "US"
                      },
                      "propertyType": "%s",
                      "usage": "PRIMARY_RESIDENCE",
                      "yearBuilt": %d,
                      "askingPrice": "%s",
                      "ownershipStatus": "FREE_AND_CLEAR",
                      "bedrooms": 3,
                      "bathrooms": 2,
                      "squareFootage": "1850.00",
                      "description": "%s"
                    }
                    """.formatted(propertyType, yearBuilt, askingPrice, description);
        }
    }

    @Nested
    @DisplayName("Must use full replacement semantics (PUT, not PATCH)")
    class MustUseFullReplacementSemantics {

        @Test
        @DisplayName("The one where a seller submits an update with all editable fields populated — accepted and updated values are returned")
        void acceptsUpdateWithAllFieldsPopulated() {
            String propertyId = createProperty("seller-put-001", "450000.00");

            MvcTestResult result = putUpdate(propertyId, "seller-put-001", "500000.00");

            assertThat(result).hasStatus(200);
            assertThat(result).bodyJson()
                    .extractingPath("$.propertyId")
                    .asString()
                    .isEqualTo(propertyId);
        }

        @Test
        @DisplayName("The one where a seller omits the description field — rejected as a missing required field")
        void rejectsUpdateWithMissingDescription() {
            String propertyId = createProperty("seller-put-002", "450000.00");

            MvcTestResult result = mvc.put().uri("/api/v1/properties/{propertyId}", propertyId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Seller-Id", "seller-put-002")
                    .content("""
                            {
                              "address": {
                                "street": "123 Maple Street",
                                "city": "Springfield",
                                "state": "IL",
                                "zip": "62701",
                                "country": "US"
                              },
                              "propertyType": "SINGLE_FAMILY",
                              "usage": "PRIMARY_RESIDENCE",
                              "yearBuilt": 1998,
                              "askingPrice": "500000.00",
                              "ownershipStatus": "FREE_AND_CLEAR",
                              "bedrooms": 3,
                              "bathrooms": 2,
                              "squareFootage": "1850.00"
                            }
                            """)
                    .exchange();

            assertThat(result).hasStatus(400);
        }
    }

    @Nested
    @DisplayName("Must reject an update when the seller does not own the property")
    class MustRejectUpdateWhenSellerDoesNotOwnProperty {

        @Test
        @DisplayName("The one where seller S2 attempts to update a property belonging to seller S1 — rejected with 403")
        void rejectsUpdateFromNonOwner() {
            String propertyId = createProperty("seller-s1-owner", "450000.00");

            MvcTestResult result = mvc.put().uri("/api/v1/properties/{propertyId}", propertyId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Seller-Id", "seller-s2-intruder")
                    .content("""
                            {
                              "address": {
                                "street": "123 Maple Street",
                                "city": "Springfield",
                                "state": "IL",
                                "zip": "62701",
                                "country": "US"
                              },
                              "propertyType": "SINGLE_FAMILY",
                              "usage": "PRIMARY_RESIDENCE",
                              "yearBuilt": 1998,
                              "askingPrice": "500000.00",
                              "ownershipStatus": "FREE_AND_CLEAR",
                              "bedrooms": 3,
                              "bathrooms": 2,
                              "squareFootage": "1850.00",
                              "description": "Attempting unauthorised update."
                            }
                            """)
                    .exchange();

            assertThat(result).hasStatus(403);
        }
    }

    @Nested
    @DisplayName("Must accept a full replacement of all editable fields when the property exists and the seller owns it")
    class MustAcceptFullReplacementWhenPropertyExistsAndSellerOwnsIt {

        @Test
        @DisplayName("The one where seller S1 updates their property's asking price from $450,000 to $500,000 and all other fields remain valid — the property is updated and the new values are returned")
        void updatesAskingPriceAndReturnsNewValues() {
            String propertyId = createProperty("seller-s1-update", "450000.00");

            MvcTestResult result = putUpdate(propertyId, "seller-s1-update", "500000.00");

            assertThat(result).hasStatus(200);
            assertThat(result).bodyJson()
                    .extractingPath("$.propertyId")
                    .asString()
                    .isEqualTo(propertyId);
            assertThat(result).bodyJson()
                    .extractingPath("$.askingPrice")
                    .convertTo(InstanceOfAssertFactories.BIG_DECIMAL)
                    .isEqualByComparingTo("500000.00");
            assertThat(result).bodyJson()
                    .extractingPath("$.description")
                    .asString()
                    .isEqualTo("Updated: freshly renovated ranch on a quiet street.");
        }

        @Test
        @DisplayName("The one where the property ID does not exist — rejected with a not-found error")
        void rejectsUpdateForNonExistentProperty() {
            MvcTestResult result = putUpdate(
                    "00000000-0000-0000-0000-000000000000",
                    "seller-s1-update",
                    "500000.00"
            );

            assertThat(result).hasStatus(404);
        }
    }
}
