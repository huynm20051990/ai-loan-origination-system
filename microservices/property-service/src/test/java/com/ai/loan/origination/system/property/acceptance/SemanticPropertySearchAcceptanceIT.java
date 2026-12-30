package com.ai.loan.origination.system.property.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.ai.loan.origination.system.property.model.SearchConstraints;
import com.ai.loan.origination.system.property.repository.SearchConstraintExtractor;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Acceptance tests for Semantic Property Search (US-PROP-006). */
@Import({
  TestSecurityConfig.class,
  SemanticPropertySearchAcceptanceIT.TestVectorConfig.class,
  SemanticPropertySearchAcceptanceIT.TestConstraintExtractorConfig.class
})
@DisplayName("Semantic Property Search")
class SemanticPropertySearchAcceptanceIT extends PostgresAcceptanceTest {

  @Autowired private MockMvcTester mvc;
  @Autowired private AtomicBoolean failOnNextIndex;

  // ---------------------------------------------------------------------------
  // Rule: Must index the property in the vector store when a seller adds a new property
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must index the property in the vector store when a seller adds a new property")
  class MustIndexPropertyWhenSellerAdds {

    @Test
    @DisplayName(
        "The one where a seller adds a 3-bedroom single family home in Austin"
            + " — the property is immediately findable by a borrower searching 'family home in Austin'")
    void propertyIsImmediatelyFindableAfterAdd() {
      mvc.post()
          .uri("/api/v1/properties")
          .contentType(MediaType.APPLICATION_JSON)
          .content(austinFamilyHomePayload())
          .exchange();

      MvcTestResult searchResult =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "family home in Austin" }
                  """)
              .exchange();

      assertThat(searchResult).hasStatusOk();
      assertThat(searchResult).bodyJson().extractingPath("$[0].propertyId").asString().isNotBlank();
    }

    @Test
    @DisplayName(
        "The one where the embedding service is down when the seller adds a property"
            + " — the entire operation fails, the property is not saved in the main database,"
            + " and an error is returned to the seller")
    void embeddingServiceDownRollsBackEntireOperation() {
      failOnNextIndex.set(true);

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  {
                    "sellerId": "seller-rollback-001",
                    "address": {
                      "street": "1 Rollback Lane",
                      "city": "Denver",
                      "state": "CO",
                      "zip": "80201",
                      "country": "US"
                    },
                    "propertyType": "SINGLE_FAMILY",
                    "usage": "PRIMARY_RESIDENCE",
                    "yearBuilt": 2000,
                    "askingPrice": "350000.00",
                    "ownershipStatus": "FREE_AND_CLEAR",
                    "bedrooms": 3,
                    "bathrooms": 2,
                    "squareFootage": "1600.00",
                    "description": "Test property for rollback scenario."
                  }
                  """)
              .exchange();

      assertThat(result).hasStatus(500);

      // The property must NOT be in the database — the transaction must have rolled back
      MvcTestResult listResult =
          mvc.get().uri("/api/v1/sellers/seller-rollback-001/properties").exchange();
      assertThat(listResult).hasStatusOk();
      assertThat(listResult).bodyJson().extractingPath("$").asArray().isEmpty();
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must re-index the property in the vector store when a seller updates a property
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must re-index the property in the vector store when a seller updates a property")
  class MustReIndexPropertyWhenSellerUpdates {

    @Test
    @DisplayName(
        "The one where a seller changes the asking price from $480,000 to $450,000"
            + " — a borrower searching 'affordable home' now finds it after the update")
    void updatedPropertyIsImmediatelyFindableAfterUpdate() {
      // Add a property whose description does NOT contain "affordable"
      String propertyId =
          addAndExtractId(
              "seller-reindex-001",
              "480000.00",
              "Grand estate with premium finishes and expansive garden.");

      // Confirm the property is NOT found by the "affordable" query before the update
      MvcTestResult beforeSearch =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "affordable home" }
                  """)
              .exchange();
      assertThat(beforeSearch).hasStatusOk();
      assertThat(beforeSearch).bodyJson().extractingPath("$").asArray().doesNotContain(propertyId);

      // Update the property: price $480,000 → $450,000, description now includes "affordable"
      mvc.put()
          .uri("/api/v1/properties/{propertyId}", propertyId)
          .contentType(MediaType.APPLICATION_JSON)
          .header("X-Seller-Id", "seller-reindex-001")
          .content(
              """
              {
                "address": {
                  "street": "99 Grand Avenue",
                  "city": "Denver",
                  "state": "CO",
                  "zip": "80201",
                  "country": "US"
                },
                "propertyType": "SINGLE_FAMILY",
                "usage": "PRIMARY_RESIDENCE",
                "yearBuilt": 2000,
                "askingPrice": "450000.00",
                "ownershipStatus": "FREE_AND_CLEAR",
                "bedrooms": 4,
                "bathrooms": 3,
                "squareFootage": "2500.00",
                "description": "Affordable home priced at $450,000 — exceptional value in Denver."
              }
              """)
          .exchange();

      // After re-indexing, the property must be findable by the new description
      MvcTestResult afterSearch =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "affordable home" }
                  """)
              .exchange();

      assertThat(afterSearch).hasStatusOk();
      assertThat(afterSearch)
          .bodyJson()
          .extractingPath("$[0].askingPrice")
          .convertTo(InstanceOfAssertFactories.BIG_DECIMAL)
          .isEqualByComparingTo("450000.00");
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must remove the property from the vector store when a seller deletes a property
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must remove the property from the vector store when a seller deletes a property")
  class MustRemovePropertyFromVectorStoreWhenSellerDeletes {

    @Autowired private VectorStore vectorStore;

    @Test
    @DisplayName(
        "The one where a seller deletes a listing"
            + " — a borrower searching for that exact property no longer sees it in results")
    void deletedPropertyIsRemovedFromVectorStoreAndNoLongerFindable() {
      String propertyId =
          addAndExtractId(
              "seller-delete-001",
              "320000.00",
              "Riverside cottage with direct water access and private dock.");

      // Confirm the property IS in the vector index before deletion
      List<UUID> beforeDelete = searchIds(vectorStore, "riverside cottage water dock", 10);
      assertThat(beforeDelete).anyMatch(id -> id.toString().equals(propertyId));

      // Delete the property
      mvc.delete().uri("/api/v1/properties/{propertyId}", UUID.fromString(propertyId)).exchange();

      // After deletion the vector store must no longer contain this entry
      List<UUID> afterDelete = searchIds(vectorStore, "riverside cottage water dock", 10);
      assertThat(afterDelete).noneMatch(id -> id.toString().equals(propertyId));
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must return properties ranked by semantic relevance to a natural language query
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must return properties ranked by semantic relevance to a natural language query")
  class MustReturnPropertiesRankedBySemanticRelevance {

    @Test
    @DisplayName(
        "The one where a borrower searches '3-bedroom single family home in Austin under $500,000'"
            + " and receives properties ordered by descending relevance score, with the closest"
            + " semantic match first")
    void propertiesAreReturnedOrderedByDescendingRelevanceScore() {
      // Both descriptions contain the unique test-specific words "penthouse", "riverview",
      // "seattle", so only these two properties match this test's query. The first has stronger
      // overlap (all three words); the second has weaker overlap (two words).
      addAndExtractId(
          "seller-rank-001",
          "975000.00",
          "Premium penthouse with stunning riverview terrace in Seattle - 3 bedrooms");
      addAndExtractId(
          "seller-rank-002", "250000.00", "Modern studio with riverview access in Seattle");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                      { "query": "penthouse riverview seattle" }
                      """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSizeGreaterThanOrEqualTo(2);

      // Scores must be in strictly descending order: closest semantic match has the highest score
      String json =
          new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
      double score0 =
          ((Number) com.jayway.jsonpath.JsonPath.read(json, "$[0].relevanceScore")).doubleValue();
      double score1 =
          ((Number) com.jayway.jsonpath.JsonPath.read(json, "$[1].relevanceScore")).doubleValue();
      assertThat(score0).isGreaterThan(score1);
    }

    @Test
    @DisplayName(
        "The one where a borrower searches 'underwater volcano lair helipad'"
            + " and receives an empty list because no properties are semantically close")
    void noMatchQueryReturnsEmptyList() {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                      { "query": "underwater volcano lair helipad" }
                      """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().isEmpty();
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must automatically extract structured constraints from the query
  //       and apply them as filters alongside semantic ranking
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName(
      "Must automatically extract structured constraints from the query and apply them as"
          + " filters alongside semantic ranking")
  class MustExtractConstraintsAndApplyFilters {

    @Test
    @DisplayName(
        "The one where a borrower searches 'condo in Denver with at least 2 bathrooms'"
            + " — the system extracts city=Denver, propertyType=CONDO, bathrooms>=2"
            + " and only properties matching all filters appear, ranked by semantic similarity")
    void filteredSearchReturnsOnlyMatchingProperties() {
      // These three must be excluded: wrong type, wrong city, insufficient bathrooms
      addPropertyWithAttributes(
          "Denver", "SINGLE_FAMILY", 3, "Spacious Denver residence, 3 bedrooms, large garden");
      addPropertyWithAttributes(
          "Austin", "CONDO", 2, "Austin condo building, 2 beautiful bathrooms");
      addPropertyWithAttributes("Denver", "CONDO", 1, "Studio Denver condo, minimal design");
      // This is the only property that satisfies all three extracted constraints
      String matchingId =
          addPropertyWithAttributes(
              "Denver", "CONDO", 2, "Contemporary Denver condo, 2 bright bathrooms");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                      { "query": "condo in Denver with at least 2 bathrooms" }
                      """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSize(1);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].propertyId")
          .asString()
          .isEqualTo(matchingId);
    }

    @Test
    @DisplayName(
        "The one where a borrower searches 'something cozy near good schools'"
            + " — no structured constraints can be extracted, so the system returns results"
            + " based on pure semantic similarity with no attribute filter")
    void noConstraintsExtractedUsesPureSemanticSearch() {
      addPropertyWithAttributes(
          "Austin", "SINGLE_FAMILY", 2, "Cozy residence near excellent schools in Austin");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                      { "query": "something cozy near good schools" }
                      """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().isNotEmpty();
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must include a full property summary and a relevance score in each result
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must include a full property summary and a relevance score in each result")
  class MustIncludeFullPropertySummaryAndRelevanceScore {

    @Test
    @DisplayName(
        "The one where a search returns two properties — the first with score 0.92 and the second"
            + " with score 0.78 — each carrying all summary fields")
    void eachResultCarriesAllSummaryFieldsAndRelevanceScore() {
      addAndExtractId(
          "seller-summary-001",
          "425000.00",
          "Elegant marbled verandah overlooking coastal terrace.");
      addAndExtractId(
          "seller-summary-002",
          "310000.00",
          "Marbled entrance pavilion overlooking coastal outlook.");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "marbled verandah coastal" }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSize(2);

      // Every required summary field must be present on both results
      assertThat(result).bodyJson().extractingPath("$[0].propertyId").asString().isNotBlank();
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].address.street")
          .asString()
          .isEqualTo("99 Grand Avenue");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].address.city")
          .asString()
          .isEqualTo("Denver");
      assertThat(result).bodyJson().extractingPath("$[0].address.state").asString().isEqualTo("CO");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].address.zip")
          .asString()
          .isEqualTo("80201");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].address.country")
          .asString()
          .isEqualTo("US");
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
          .extractingPath("$[0].askingPrice")
          .convertTo(InstanceOfAssertFactories.BIG_DECIMAL)
          .isPositive();
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].bedrooms")
          .convertTo(InstanceOfAssertFactories.INTEGER)
          .isEqualTo(4);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[0].bathrooms")
          .convertTo(InstanceOfAssertFactories.INTEGER)
          .isEqualTo(3);

      assertThat(result).bodyJson().extractingPath("$[1].propertyId").asString().isNotBlank();
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].address.street")
          .asString()
          .isEqualTo("99 Grand Avenue");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].address.city")
          .asString()
          .isEqualTo("Denver");
      assertThat(result).bodyJson().extractingPath("$[1].address.state").asString().isEqualTo("CO");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].address.zip")
          .asString()
          .isEqualTo("80201");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].address.country")
          .asString()
          .isEqualTo("US");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].propertyType")
          .asString()
          .isEqualTo("SINGLE_FAMILY");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].usage")
          .asString()
          .isEqualTo("PRIMARY_RESIDENCE");
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].askingPrice")
          .convertTo(InstanceOfAssertFactories.BIG_DECIMAL)
          .isPositive();
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].bedrooms")
          .convertTo(InstanceOfAssertFactories.INTEGER)
          .isEqualTo(4);
      assertThat(result)
          .bodyJson()
          .extractingPath("$[1].bathrooms")
          .convertTo(InstanceOfAssertFactories.INTEGER)
          .isEqualTo(3);

      // Relevance scores must be in (0.0, 1.0] and strictly descending
      String json =
          new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
      double score0 =
          ((Number) com.jayway.jsonpath.JsonPath.read(json, "$[0].relevanceScore")).doubleValue();
      double score1 =
          ((Number) com.jayway.jsonpath.JsonPath.read(json, "$[1].relevanceScore")).doubleValue();
      assertThat(score0).isGreaterThan(0.0).isLessThanOrEqualTo(1.0);
      assertThat(score1).isGreaterThan(0.0).isLessThanOrEqualTo(1.0);
      assertThat(score0).isGreaterThan(score1);
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must return an empty list when no properties match
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must return an empty list when no properties match")
  class MustReturnEmptyListWhenNoPropertiesMatch {

    @Test
    @DisplayName(
        "The one where the query filters for city=Atlantis and no stored properties match"
            + " — the response is an empty list with HTTP 200, not an error")
    void filterExcludesAllResultsReturnsEmptyListWithOk() {
      // Property is in Denver (not Atlantis) — matches semantically but is excluded by the filter
      addAndExtractId(
          "seller-atlantis-001",
          "380000.00",
          "Spectacular highlands estate beside pristine alpine lake.");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "highlands estate in atlantis" }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().isEmpty();
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must cap results at a default limit of 10, configurable between 1 and 50
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must cap results at a default limit of 10, configurable between 1 and 50")
  class MustCapResultsAtDefaultLimitOfTenConfigurableBetweenOneAndFifty {

    @Test
    @DisplayName("The one where 25 query matches with limit omitted returns the default 10 results")
    void omittedLimitDefaultsToTen() {
      for (int i = 0; i < 11; i++) {
        addAndExtractId(
            "seller-cb-" + String.format("%02d", i),
            "300000.00",
            "Cobblestone townhouse unit " + i + " beside historic arch.");
      }

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "cobblestone townhouse historic arch" }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSize(10);
    }

    @Test
    @DisplayName("The one where 25 query matches with limit=5 returns exactly 5 results")
    void explicitLimitCapsResults() {
      for (int i = 0; i < 6; i++) {
        addAndExtractId(
            "seller-cr-" + String.format("%02d", i),
            "300000.00",
            "Crimson brick apartment suite " + i + " in modern complex.");
      }

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "crimson brick apartment", "limit": 5 }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSize(5);
    }

    @Test
    @DisplayName("The one where 3 query matches with limit=20 returns all 3 results")
    void fewerMatchesThanLimitReturnsAll() {
      for (int i = 0; i < 3; i++) {
        addAndExtractId(
            "seller-pg-" + String.format("%02d", i),
            "300000.00",
            "Pergola courtyard alcove villa unit " + i + " retreat.");
      }

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "pergola courtyard alcove", "limit": 20 }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().hasSize(3);
    }

    @org.junit.jupiter.params.ParameterizedTest(
        name = "The one where limit={0} is outside the 1–50 range and is rejected with 400")
    @org.junit.jupiter.params.provider.ValueSource(ints = {0, 51})
    void limitOutOfRangeIsRejectedWith400(int invalidLimit) {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "any search", "limit": %d }
                  """
                      .formatted(invalidLimit))
              .exchange();

      assertThat(result).hasStatus(400);
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must reject blank or empty queries with 400 Bad Request
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName("Must reject blank or empty queries with 400 Bad Request")
  class MustRejectBlankOrEmptyQueriesWith400 {

    @org.junit.jupiter.params.ParameterizedTest(
        name = "The one where a borrower submits a query of \"{0}\" and receives 400 Bad Request")
    @org.junit.jupiter.params.provider.ValueSource(strings = {"", "   "})
    void blankOrEmptyQueryIsRejectedWith400(String blankQuery) {
      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "%s" }
                  """
                      .formatted(blankQuery))
              .exchange();

      assertThat(result).hasStatus(400);
    }
  }

  // ---------------------------------------------------------------------------
  // Rule: Must fall back to pure semantic search when the LLM tool-calling step
  //       fails or times out
  // ---------------------------------------------------------------------------

  @Nested
  @DisplayName(
      "Must fall back to pure semantic search when the LLM tool-calling step fails or times out")
  class MustFallBackToPureSemanticSearchWhenLlmFails {

    @Test
    @DisplayName(
        "The one where the LLM call times out — the system executes a direct vector similarity"
            + " search with the raw query and no filter, and still returns semantically ranked"
            + " results with HTTP 200")
    void llmTimeoutFallsBackToPureSemanticSearch() {
      addAndExtractId(
          "seller-fallback-001",
          "310000.00",
          "Lakefront cabin near fishing pier and private boathouse.");

      MvcTestResult result =
          mvc.post()
              .uri("/api/v1/properties/search")
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                  """
                  { "query": "lakefront cabin fishing pier" }
                  """)
              .exchange();

      assertThat(result).hasStatusOk();
      assertThat(result).bodyJson().extractingPath("$").asArray().isNotEmpty();
    }
  }

  // ---------------------------------------------------------------------------
  // Test infrastructure — word-matching stub replacing the no-op vector store
  // ---------------------------------------------------------------------------

  /**
   * Provides a stub {@link VectorStore} backed by an in-memory map. The stub uses simple
   * word-overlap matching between the query and the indexed document text, so tests can distinguish
   * between a property whose text matches the query and one whose text does not.
   *
   * <p>This lets the re-indexing tests confirm that a stale entry (old text) is replaced by a fresh
   * entry (new text) after each write operation.
   */
  @TestConfiguration
  static class TestVectorConfig {

    @Bean
    @Primary
    AtomicBoolean failOnNextIndex() {
      return new AtomicBoolean(false);
    }

    @Bean
    @Primary
    VectorStore vectorStore(AtomicBoolean failOnNextIndex) {
      return new VectorStore() {
        private final ConcurrentHashMap<String, Document> index = new ConcurrentHashMap<>();

        @Override
        public void add(List<Document> documents) {
          if (failOnNextIndex.getAndSet(false)) {
            throw new RuntimeException("Embedding service unavailable");
          }
          documents.forEach(d -> index.put(d.getId(), d));
        }

        @Override
        public void delete(List<String> idList) {
          idList.forEach(index::remove);
        }

        @Override
        public void delete(Filter.Expression filterExpression) {}

        @Override
        public List<Document> similaritySearch(SearchRequest request) {
          String lowerQuery = request.getQuery().toLowerCase();
          String[] queryWords = lowerQuery.split("\\s+");
          return index.values().stream()
              .filter(
                  d -> {
                    String text = d.getText().toLowerCase();
                    boolean textMatch = false;
                    for (String word : queryWords) {
                      if (word.length() > 3 && text.contains(word)) {
                        textMatch = true;
                        break;
                      }
                    }
                    if (!textMatch) {
                      return false;
                    }
                    if (request.getFilterExpression() != null) {
                      return evaluateFilter(request.getFilterExpression(), d.getMetadata());
                    }
                    return true;
                  })
              .limit(request.getTopK())
              .toList();
        }

        private boolean evaluateFilter(Filter.Expression expression, Map<String, Object> metadata) {
          return switch (expression.type()) {
            case AND ->
                evaluateFilter((Filter.Expression) expression.left(), metadata)
                    && evaluateFilter((Filter.Expression) expression.right(), metadata);
            case OR ->
                evaluateFilter((Filter.Expression) expression.left(), metadata)
                    || evaluateFilter((Filter.Expression) expression.right(), metadata);
            case EQ -> {
              String key = ((Filter.Key) expression.left()).key();
              Object filterVal = ((Filter.Value) expression.right()).value();
              Object metaVal = metadata.get(key);
              yield filterVal.toString().equals(metaVal != null ? metaVal.toString() : null);
            }
            case GTE -> {
              String key = ((Filter.Key) expression.left()).key();
              Object filterVal = ((Filter.Value) expression.right()).value();
              Object metaVal = metadata.get(key);
              if (metaVal == null) {
                yield false;
              }
              yield toDouble(metaVal) >= toDouble(filterVal);
            }
            case GT -> {
              String key = ((Filter.Key) expression.left()).key();
              Object filterVal = ((Filter.Value) expression.right()).value();
              Object metaVal = metadata.get(key);
              if (metaVal == null) {
                yield false;
              }
              yield toDouble(metaVal) > toDouble(filterVal);
            }
            case LTE -> {
              String key = ((Filter.Key) expression.left()).key();
              Object filterVal = ((Filter.Value) expression.right()).value();
              Object metaVal = metadata.get(key);
              if (metaVal == null) {
                yield false;
              }
              yield toDouble(metaVal) <= toDouble(filterVal);
            }
            case LT -> {
              String key = ((Filter.Key) expression.left()).key();
              Object filterVal = ((Filter.Value) expression.right()).value();
              Object metaVal = metadata.get(key);
              if (metaVal == null) {
                yield false;
              }
              yield toDouble(metaVal) < toDouble(filterVal);
            }
            default -> true;
          };
        }

        private double toDouble(Object val) {
          return Double.parseDouble(val.toString());
        }
      };
    }
  }

  /**
   * Provides a stub {@link SearchConstraintExtractor} that recognises the specific query used in
   * filter-based acceptance tests and returns pre-built constraints for it.
   */
  @TestConfiguration
  static class TestConstraintExtractorConfig {

    @Bean("searchConstraintExtractor")
    @Primary
    SearchConstraintExtractor searchConstraintExtractor() {
      return query -> {
        if (query.equals("condo in Denver with at least 2 bathrooms")) {
          return new SearchConstraints(
              "city == 'denver' AND propertyType == 'condo' AND baths >= 2", "condo");
        }
        if (query.equals("highlands estate in atlantis")) {
          return new SearchConstraints("city == 'atlantis'", "highlands estate");
        }
        if (query.equals("lakefront cabin fishing pier")) {
          throw new RuntimeException("LLM call timed out");
        }
        return SearchConstraints.noFilter(query);
      };
    }
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  /**
   * Adds a property and extracts its {@code propertyId} from the 201 response body using the same
   * regex convention as {@link UpdatePropertyAcceptanceIT}.
   */
  private String addAndExtractId(String sellerId, String askingPrice, String description) {
    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "sellerId": "%s",
                  "address": {
                    "street": "99 Grand Avenue",
                    "city": "Denver",
                    "state": "CO",
                    "zip": "80201",
                    "country": "US"
                  },
                  "propertyType": "SINGLE_FAMILY",
                  "usage": "PRIMARY_RESIDENCE",
                  "yearBuilt": 2000,
                  "askingPrice": "%s",
                  "ownershipStatus": "FREE_AND_CLEAR",
                  "bedrooms": 4,
                  "bathrooms": 3,
                  "squareFootage": "2500.00",
                  "description": "%s"
                }
                """
                    .formatted(sellerId, askingPrice, description))
            .exchange();
    assertThat(result).hasStatus(201);
    return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8)
        .replaceAll(".*\"propertyId\":\"([^\"]+)\".*", "$1");
  }

  /** Adds a property with specific city, type, bathrooms, and description for filter tests. */
  private String addPropertyWithAttributes(
      String city, String propertyType, int bathrooms, String description) {
    MvcTestResult result =
        mvc.post()
            .uri("/api/v1/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "sellerId": "seller-filter-001",
                  "address": {
                    "street": "1 Main Street",
                    "city": "%s",
                    "state": "CO",
                    "zip": "80201",
                    "country": "US"
                  },
                  "propertyType": "%s",
                  "usage": "PRIMARY_RESIDENCE",
                  "yearBuilt": 2010,
                  "askingPrice": "400000.00",
                  "ownershipStatus": "FREE_AND_CLEAR",
                  "bedrooms": 3,
                  "bathrooms": %d,
                  "squareFootage": "1500.00",
                  "description": "%s"
                }
                """
                    .formatted(city, propertyType, bathrooms, description))
            .exchange();
    assertThat(result).hasStatus(201);
    return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8)
        .replaceAll(".*\"propertyId\":\"([^\"]+)\".*", "$1");
  }

  private static List<UUID> searchIds(VectorStore store, String query, int topK) {
    return store.similaritySearch(SearchRequest.builder().query(query).topK(topK).build()).stream()
        .map(d -> UUID.fromString(d.getId()))
        .toList();
  }

  private String austinFamilyHomePayload() {
    return """
        {
          "sellerId": "seller-index-001",
          "address": {
            "street": "42 Oak Drive",
            "city": "Austin",
            "state": "TX",
            "zip": "78701",
            "country": "US"
          },
          "propertyType": "SINGLE_FAMILY",
          "usage": "PRIMARY_RESIDENCE",
          "yearBuilt": 2005,
          "askingPrice": "475000.00",
          "ownershipStatus": "FREE_AND_CLEAR",
          "bedrooms": 3,
          "bathrooms": 2,
          "squareFootage": "1800.00",
          "description": "Bright 3-bedroom family home in a quiet Austin neighbourhood."
        }
        """;
  }
}
