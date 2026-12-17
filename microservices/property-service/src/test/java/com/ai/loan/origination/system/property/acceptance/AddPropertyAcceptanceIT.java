package com.ai.loan.origination.system.property.acceptance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import org.assertj.core.api.InstanceOfAssertFactories;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Add Real Estate Property")
class AddPropertyAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    private MvcTestResult postWithYearBuilt(int yearBuilt) {
        return mvc.post().uri("/api/v1/properties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "sellerId": "seller-001",
                          "address": {
                            "street": "123 Maple Street",
                            "city": "Springfield",
                            "state": "IL",
                            "zip": "62701",
                            "country": "US"
                          },
                          "propertyType": "SINGLE_FAMILY",
                          "usage": "PRIMARY_RESIDENCE",
                          "yearBuilt": %d,
                          "askingPrice": "450000.00",
                          "ownershipStatus": "FREE_AND_CLEAR",
                          "bedrooms": 3,
                          "bathrooms": 2,
                          "squareFootage": "1850.00",
                          "description": "Well-maintained ranch on a quiet street."
                        }
                        """.formatted(yearBuilt))
                .exchange();
    }

    private MvcTestResult postWithAskingPrice(String askingPrice) {
        return mvc.post().uri("/api/v1/properties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "sellerId": "seller-001",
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
                          "askingPrice": %s,
                          "ownershipStatus": "FREE_AND_CLEAR",
                          "bedrooms": 3,
                          "bathrooms": 2,
                          "squareFootage": "1850.00",
                          "description": "Well-maintained ranch on a quiet street."
                        }
                        """.formatted(askingPrice))
                .exchange();
    }

    private MvcTestResult postProperty(String propertyType, String usage) {
        return mvc.post().uri("/api/v1/properties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "sellerId": "seller-001",
                          "address": {
                            "street": "123 Maple Street",
                            "city": "Springfield",
                            "state": "IL",
                            "zip": "62701",
                            "country": "US"
                          },
                          "propertyType": "%s",
                          "usage": "%s",
                          "yearBuilt": 1998,
                          "askingPrice": "450000.00",
                          "ownershipStatus": "FREE_AND_CLEAR",
                          "bedrooms": 3,
                          "bathrooms": 2,
                          "squareFootage": "1850.00",
                          "description": "Well-maintained ranch on a quiet street."
                        }
                        """.formatted(propertyType, usage))
                .exchange();
    }

    @Nested
    @DisplayName("Must reject a submission when any required field is missing")
    class MustRejectWhenRequiredFieldMissing {

        @Test
        @DisplayName("The one where a seller provides every field except asking price and the property is not saved")
        void rejectsSubmissionMissingAskingPrice() {
            MvcTestResult result = mvc.post().uri("/api/v1/properties")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "sellerId": "seller-001",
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
                              "ownershipStatus": "FREE_AND_CLEAR",
                              "bedrooms": 3,
                              "bathrooms": 2,
                              "squareFootage": "1850.00",
                              "description": "Well-maintained ranch on a quiet street."
                            }
                            """)
                    .exchange();

            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson()
                    .extractingPath("$.violations[0].field")
                    .asString()
                    .isEqualTo("askingPrice");
        }

        @Test
        @DisplayName("The one where every required field is present and the property saves")
        void acceptsSubmissionWithAllRequiredFields() {
            MvcTestResult result = mvc.post().uri("/api/v1/properties")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "sellerId": "seller-001",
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
            assertThat(result).bodyJson()
                    .extractingPath("$.propertyId")
                    .asString()
                    .isNotBlank();
        }
    }

    @Nested
    @DisplayName("Must accept only a configured property type and usage")
    class MustAcceptOnlyConfiguredPropertyTypeAndUsage {

        @ParameterizedTest(name = "The one where {0} with {1} is accepted")
        @CsvSource({
                "SINGLE_FAMILY, PRIMARY_RESIDENCE",
                "CONDO,         INVESTMENT",
                "MULTI_FAMILY,  PRIMARY_RESIDENCE",
                "COMMERCIAL,    INVESTMENT",
        })
        void acceptsConfiguredPropertyTypesAndUsages(String propertyType, String usage) {
            assertThat(postProperty(propertyType, usage)).hasStatus(201);
        }

        @Test
        @DisplayName("The one where HOUSEBOAT is not a configured type and is rejected with a violation")
        void rejectsHouseboatAsUnconfiguredType() {
            MvcTestResult result = postProperty("HOUSEBOAT", "PRIMARY_RESIDENCE");

            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson()
                    .extractingPath("$.violations[0].field")
                    .asString()
                    .isEqualTo("propertyType");
        }
    }

    @Nested
    @DisplayName("Must let a seller hold multiple properties")
    class MustLetSellerHoldMultipleProperties {

        @Test
        @DisplayName("The one where a seller adds a second property and both remain in their listings")
        void sellerCanHoldMultipleProperties() {
            String sellerId = "seller-multi-001";

            MvcTestResult first = mvc.post().uri("/api/v1/properties")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(validProperty(sellerId, "100 First Street"))
                    .exchange();
            MvcTestResult second = mvc.post().uri("/api/v1/properties")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(validProperty(sellerId, "200 Second Avenue"))
                    .exchange();

            assertThat(first).hasStatus(201);
            assertThat(second).hasStatus(201);

            MvcTestResult listing = mvc.get()
                    .uri("/api/v1/sellers/{sellerId}/properties", sellerId)
                    .exchange();

            assertThat(listing).hasStatus(200);
            assertThat(listing).bodyJson()
                    .extractingPath("$")
                    .asArray()
                    .hasSize(2);
        }

        private String validProperty(String sellerId, String street) {
            return """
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
                      "askingPrice": "450000.00",
                      "ownershipStatus": "FREE_AND_CLEAR",
                      "bedrooms": 3,
                      "bathrooms": 2,
                      "squareFootage": "1850.00",
                      "description": "Well-maintained ranch on a quiet street."
                    }
                    """.formatted(sellerId, street);
        }
    }

    @Nested
    @DisplayName("Must reject a year built that is in the future")
    class MustRejectFutureYearBuilt {

        @ParameterizedTest(name = "The one where year built {0} results in status {1}")
        @CsvSource({
                "1920, 201",
                "2026, 201",
                "2027, 400",
        })
        void yearBuiltBoundaries(int yearBuilt, int expectedStatus) {
            assertThat(postWithYearBuilt(yearBuilt)).hasStatus(expectedStatus);
        }
    }

    @Nested
    @DisplayName("Must reject an asking price that is not a positive amount")
    class MustRejectNonPositiveAskingPrice {

        @ParameterizedTest(name = "The one where asking price {0} results in status {1}")
        @CsvSource({
                "\"450000.00\",    201",
                "\"25000000.00\",  201",
                "\"0.00\",         400",
                "\"-10000.00\",    400",
        })
        void askingPriceBoundaries(String askingPrice, int expectedStatus) {
            assertThat(postWithAskingPrice(askingPrice)).hasStatus(expectedStatus);
        }
    }
}
