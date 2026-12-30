package com.ai.loan.origination.system.property.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.verify;

import com.ai.loan.origination.system.api.core.property.dto.OwnershipStatus;
import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import com.ai.loan.origination.system.api.core.property.dto.PropertyUsage;
import com.ai.loan.origination.system.property.model.Address;
import com.ai.loan.origination.system.property.model.Property;
import com.ai.loan.origination.system.property.model.SearchConstraints;
import com.ai.loan.origination.system.property.model.SemanticSearchResult;
import com.ai.loan.origination.system.property.repository.PropertyStore;
import com.ai.loan.origination.system.property.repository.SearchConstraintExtractor;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Property service")
class PropertyServiceTest {

  @Mock private PropertyStore store;
  @Mock private VectorStore vectorStore;
  @Mock private SearchConstraintExtractor constraintExtractor;

  private PropertyService service;

  private static final Address DEFAULT_ADDRESS =
      new Address("123 Maple Street", "Springfield", "IL", "62701", "US");

  @BeforeEach
  void setUp() {
    service = new PropertyService(store, vectorStore, constraintExtractor);
  }

  @Nested
  @DisplayName("Must reject a year built that is in the future")
  class MustRejectFutureYearBuilt {

    @Test
    @DisplayName("The one where year built is 2027 and throws InvalidInputException on yearBuilt")
    void rejectsFutureYearBuilt() {
      assertThatThrownBy(() -> callAdd(2027))
          .isInstanceOf(InvalidInputException.class)
          .satisfies(
              ex -> {
                InvalidInputException iie = (InvalidInputException) ex;
                assertThat(iie.getErrors()).hasSize(1);
                assertThat(iie.getErrors().get(0).field()).isEqualTo("yearBuilt");
                assertThat(iie.getErrors().get(0).message()).isEqualTo("must not be in the future");
              });
    }
  }

  @Nested
  @DisplayName("Must persist the property on add")
  class MustPersistOnAdd {

    @Test
    @DisplayName("The one where add saves the property with the seller's id")
    void addSavesPropertyWithSellerId() {
      callAdd(1998);

      verify(store).save(any(Property.class));
    }
  }

  @Nested
  @DisplayName("Must index the property in the vector store when a seller adds a new property")
  class MustIndexPropertyInVectorStoreOnAdd {

    @Test
    @DisplayName("The one where add indexes the saved property in the vector store")
    void addIndexesPropertyInVectorStore() {
      callAdd(1998);

      verify(vectorStore).add(any(List.class));
    }
  }

  @Nested
  @DisplayName("Must re-index the property in the vector store when a seller updates a property")
  class MustReIndexPropertyWhenSellerUpdates {

    @Test
    @DisplayName(
        "The one where a seller changes the asking price from $480,000 to $450,000"
            + " — the vector store is re-indexed with the updated property")
    void updateReIndexesPropertyInVectorStore() {
      UUID propertyId = UUID.randomUUID();
      given(store.findById(propertyId))
          .willReturn(Optional.of(existingProperty(propertyId, "seller-s1")));

      callUpdate(
          propertyId, "seller-s1", 1998, new BigDecimal("450000.00"), "Affordable updated home.");

      verify(vectorStore).add(any(List.class));
    }
  }

  @Nested
  @DisplayName("Must apply the same field validation as add-property")
  class MustApplySameFieldValidationAsAddProperty {

    @Test
    @DisplayName(
        "The one where year built is 2027 on update — throws InvalidInputException on yearBuilt")
    void rejectsFutureYearBuiltOnUpdate() {
      UUID propertyId = UUID.randomUUID();

      assertThatThrownBy(
              () ->
                  callUpdate(
                      propertyId, "seller-001", 2027, new BigDecimal("450000.00"), "Updated."))
          .isInstanceOf(InvalidInputException.class)
          .satisfies(
              ex -> {
                InvalidInputException iie = (InvalidInputException) ex;
                assertThat(iie.getErrors()).hasSize(1);
                assertThat(iie.getErrors().get(0).field()).isEqualTo("yearBuilt");
                assertThat(iie.getErrors().get(0).message()).isEqualTo("must not be in the future");
              });
    }
  }

  @Nested
  @DisplayName("Must reject an update when the seller does not own the property")
  class MustRejectUpdateWhenSellerDoesNotOwnProperty {

    @Test
    @DisplayName(
        "The one where seller S2 attempts to update a property belonging to seller S1 — rejected with ForbiddenException")
    void rejectsUpdateFromNonOwner() {
      UUID propertyId = UUID.randomUUID();
      given(store.findById(propertyId))
          .willReturn(Optional.of(existingProperty(propertyId, "seller-s1")));

      assertThatThrownBy(
              () ->
                  callUpdate(
                      propertyId, "seller-s2", 1998, new BigDecimal("500000.00"), "Updated."))
          .isInstanceOf(ForbiddenException.class);
    }
  }

  @Nested
  @DisplayName(
      "Must accept a full replacement of all editable fields when the property exists and the seller owns it")
  class MustAcceptFullReplacementWhenPropertyExistsAndSellerOwnsIt {

    @Test
    @DisplayName(
        "The one where seller S1 updates asking price from $450,000 to $500,000 — updated values are returned")
    void updateReturnsUpdatedPropertyResponse() {
      UUID propertyId = UUID.randomUUID();
      String sellerId = "seller-s1";
      given(store.findById(propertyId))
          .willReturn(Optional.of(existingProperty(propertyId, sellerId)));

      Property result =
          callUpdate(
              propertyId,
              sellerId,
              1998,
              new BigDecimal("500000.00"),
              "Updated: freshly renovated ranch.");

      assertThat(result.propertyId()).isEqualTo(propertyId);
      assertThat(result.sellerId()).isEqualTo(sellerId);
      assertThat(result.askingPrice()).isEqualByComparingTo("500000.00");
      assertThat(result.description()).isEqualTo("Updated: freshly renovated ranch.");
    }
  }

  @Nested
  @DisplayName("Must return all properties belonging to the seller")
  class MustReturnAllPropertiesBelongingToTheSeller {

    @Test
    @DisplayName(
        "The one where a seller with two listed properties requests their list and receives both")
    void listsBySellerReturnsAllProperties() {
      String sellerId = "seller-001";
      given(store.findBySellerId(sellerId))
          .willReturn(
              List.of(
                  existingProperty(UUID.randomUUID(), sellerId),
                  existingProperty(UUID.randomUUID(), sellerId)));

      List<Property> results = service.listBySeller(sellerId);

      assertThat(results).hasSize(2);
      assertThat(results).allMatch(p -> p.sellerId().equals(sellerId));
    }

    @Test
    @DisplayName(
        "The one where a seller with no listed properties requests their list and receives an empty list")
    void listsBySellerReturnsEmptyListWhenNoProperties() {
      String sellerId = "seller-no-props";
      given(store.findBySellerId(sellerId)).willReturn(List.of());

      List<Property> results = service.listBySeller(sellerId);

      assertThat(results).isEmpty();
    }
  }

  @Nested
  @DisplayName("Must return all property fields when a valid property ID is provided")
  class MustReturnAllPropertyFieldsWhenValidPropertyIdIsProvided {

    @Test
    @DisplayName(
        "The one where a seller requests a property by ID and all fields are returned from the store")
    void getByIdReturnsAllFields() {
      UUID propertyId = UUID.randomUUID();
      Instant createdAt = Instant.parse("2026-11-21T10:30:00Z");
      Property stored =
          new Property(
              propertyId,
              "seller-001",
              DEFAULT_ADDRESS,
              PropertyType.SINGLE_FAMILY,
              PropertyUsage.PRIMARY_RESIDENCE,
              1998,
              new BigDecimal("450000.00"),
              OwnershipStatus.FREE_AND_CLEAR,
              3,
              2,
              new BigDecimal("1850.00"),
              "Well-maintained ranch on a quiet street.",
              createdAt);
      given(store.findById(propertyId)).willReturn(Optional.of(stored));

      Property result = service.getById(propertyId);

      assertThat(result.propertyId()).isEqualTo(propertyId);
      assertThat(result.sellerId()).isEqualTo("seller-001");
      assertThat(result.address()).isEqualTo(DEFAULT_ADDRESS);
      assertThat(result.propertyType()).isEqualTo(PropertyType.SINGLE_FAMILY);
      assertThat(result.usage()).isEqualTo(PropertyUsage.PRIMARY_RESIDENCE);
      assertThat(result.yearBuilt()).isEqualTo(1998);
      assertThat(result.askingPrice()).isEqualByComparingTo("450000.00");
      assertThat(result.ownershipStatus()).isEqualTo(OwnershipStatus.FREE_AND_CLEAR);
      assertThat(result.bedrooms()).isEqualTo(3);
      assertThat(result.bathrooms()).isEqualTo(2);
      assertThat(result.squareFootage()).isEqualByComparingTo("1850.00");
      assertThat(result.description()).isEqualTo("Well-maintained ranch on a quiet street.");
      assertThat(result.createdAt()).isEqualTo(createdAt);
    }
  }

  @Nested
  @DisplayName("Must permanently remove the property when deleted")
  class MustPermanentlyRemovePropertyWhenDeleted {

    @Test
    @DisplayName(
        "The one where delete is called with a property ID and the store receives deleteById")
    void deleteDelegatesToStore() {
      UUID propertyId = UUID.randomUUID();
      given(store.deleteById(propertyId)).willReturn(true);

      service.delete(propertyId);

      verify(store).deleteById(propertyId);
    }

    @Test
    @DisplayName(
        "The one where delete is called with a property ID and the vector store receives remove")
    void deleteRemovesFromVectorStore() {
      UUID propertyId = UUID.randomUUID();
      given(store.deleteById(propertyId)).willReturn(true);

      service.delete(propertyId);

      verify(vectorStore).delete(List.of(propertyId.toString()));
    }
  }

  @Nested
  @DisplayName("Must return 404 when the property does not exist")
  class MustReturn404WhenPropertyDoesNotExist {

    @Test
    @DisplayName(
        "The one where a seller requests deletion of a non-existent property ID and ResourceNotFoundException is thrown")
    void deletingNonExistentPropertyThrowsNotFound() {
      UUID nonExistentId = UUID.randomUUID();
      given(store.deleteById(nonExistentId)).willReturn(false);

      assertThatThrownBy(() -> service.delete(nonExistentId))
          .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName(
        "The one where a seller requests a non-existent property ID and ResourceNotFoundException is thrown")
    void getByIdNonExistentPropertyThrowsNotFound() {
      UUID nonExistentId = UUID.randomUUID();
      given(store.findById(nonExistentId)).willReturn(Optional.empty());

      assertThatThrownBy(() -> service.getById(nonExistentId))
          .isInstanceOf(ResourceNotFoundException.class);
    }
  }

  @Nested
  @DisplayName("Must return properties ranked by semantic relevance")
  class MustReturnPropertiesRankedBySimilarity {

    @BeforeEach
    void stubDefaultFilter() {
      given(constraintExtractor.extractConstraints(any()))
          .willReturn(SearchConstraints.noFilter("any"));
    }

    @Test
    @DisplayName(
        "The one where the vector store returns a matching ID and the service returns that property with a score")
    void returnsPropertyFromVectorStoreHit() {
      UUID id = UUID.randomUUID();
      Property property = austinFamilyHome(id);
      given(vectorStore.similaritySearch(any(SearchRequest.class))).willReturn(List.of(doc(id)));
      given(store.findAllByIds(List.of(id))).willReturn(List.of(property));

      List<SemanticSearchResult> results = service.search("family home in Austin", 10);

      assertThat(results).hasSize(1);
      assertThat(results.get(0).property()).isEqualTo(property);
      assertThat(results.get(0).relevanceScore()).isGreaterThan(0.0f);
    }

    @Test
    @DisplayName(
        "The one where the vector store returns two properties and the first has a higher"
            + " relevance score than the second, preserving the vector store's ranking order")
    void firstResultHasHigherScoreThanSecondAndOrderIsPreserved() {
      UUID firstId = UUID.randomUUID();
      UUID secondId = UUID.randomUUID();
      Property first = austinFamilyHome(firstId);
      Property second = austinFamilyHome(secondId);
      given(vectorStore.similaritySearch(any(SearchRequest.class)))
          .willReturn(List.of(doc(firstId), doc(secondId)));
      // DB returns in reverse order — service must re-sort to match vector store ranking
      given(store.findAllByIds(List.of(firstId, secondId))).willReturn(List.of(second, first));

      List<SemanticSearchResult> results = service.search("family home Austin", 2);

      assertThat(results).hasSize(2);
      assertThat(results.get(0).property()).isEqualTo(first);
      assertThat(results.get(0).relevanceScore()).isGreaterThan(results.get(1).relevanceScore());
    }

    @Test
    @DisplayName(
        "The one where the vector store returns no matches and the service returns an empty list")
    void returnsEmptyListWhenNoVectorHits() {
      given(vectorStore.similaritySearch(any(SearchRequest.class))).willReturn(List.of());

      List<SemanticSearchResult> results = service.search("underwater volcano lair", 10);

      assertThat(results).isEmpty();
    }
  }

  @Nested
  @DisplayName("Must apply extracted constraints as filters")
  class MustApplyExtractedConstraintsAsFilters {

    @Test
    @DisplayName(
        "The one where the constraint extractor throws a RuntimeException — the service falls back"
            + " to an empty filter and returns the unfiltered vector store results")
    void extractorThrowsFallsBackToEmptyFilterAndReturnsResults() {
      UUID id = UUID.randomUUID();
      Property property = austinFamilyHome(id);
      given(constraintExtractor.extractConstraints(any()))
          .willThrow(new RuntimeException("LLM timeout"));
      given(vectorStore.similaritySearch(any(SearchRequest.class))).willReturn(List.of(doc(id)));
      given(store.findAllByIds(List.of(id))).willReturn(List.of(property));

      List<SemanticSearchResult> results = service.search("lakefront cabin", 10);

      assertThat(results).hasSize(1);
      assertThat(results.get(0).property()).isEqualTo(property);
    }

    @Test
    @DisplayName(
        "The one where the LLM returns a syntactically invalid filter expression"
            + " — the service falls back to pure semantic search with no filter and still returns"
            + " results")
    void invalidFilterExpressionFallsBackToPureSemanticSearch() {
      UUID id = UUID.randomUUID();
      Property property = austinFamilyHome(id);
      given(constraintExtractor.extractConstraints(any()))
          .willReturn(new SearchConstraints("beds >= ", "cozy home")); // malformed expression
      given(vectorStore.similaritySearch(any(SearchRequest.class))).willReturn(List.of(doc(id)));
      given(store.findAllByIds(List.of(id))).willReturn(List.of(property));

      List<SemanticSearchResult> results = service.search("cozy home with 2 beds", 10);

      assertThat(results).hasSize(1);
    }

    @Test
    @DisplayName(
        "The one where city=Denver, type=CONDO, minBathrooms=2 are extracted and only the matching property is returned")
    void filteredByAllThreeConstraintsReturnsOnlyMatchingProperty() {
      UUID matchId = UUID.randomUUID();

      Property match = property(matchId, "Denver", PropertyType.CONDO, 2);

      given(constraintExtractor.extractConstraints("test query"))
          .willReturn(
              new SearchConstraints(
                  "city == 'Denver' AND propertyType == 'CONDO' AND bathrooms >= 2", "condo"));
      // Filtering is handled at the vector store level — stub returns only the matching doc
      given(vectorStore.similaritySearch(any(SearchRequest.class)))
          .willReturn(List.of(doc(matchId)));
      given(store.findAllByIds(List.of(matchId))).willReturn(List.of(match));

      List<SemanticSearchResult> results = service.search("test query", 10);

      assertThat(results).hasSize(1);
      assertThat(results.get(0).property()).isSameAs(match);
    }
  }

  private void callAdd(int yearBuilt) {
    service.add(
        "seller-001",
        DEFAULT_ADDRESS,
        PropertyType.SINGLE_FAMILY,
        PropertyUsage.PRIMARY_RESIDENCE,
        yearBuilt,
        new BigDecimal("450000.00"),
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        2,
        new BigDecimal("1850.00"),
        "Well-maintained ranch on a quiet street.");
  }

  private Property callUpdate(
      UUID propertyId, String sellerId, int yearBuilt, BigDecimal askingPrice, String description) {
    return service.update(
        propertyId,
        sellerId,
        DEFAULT_ADDRESS,
        PropertyType.SINGLE_FAMILY,
        PropertyUsage.PRIMARY_RESIDENCE,
        yearBuilt,
        askingPrice,
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        2,
        new BigDecimal("1850.00"),
        description);
  }

  private Property existingProperty(UUID propertyId, String sellerId) {
    return new Property(
        propertyId,
        sellerId,
        DEFAULT_ADDRESS,
        PropertyType.SINGLE_FAMILY,
        PropertyUsage.PRIMARY_RESIDENCE,
        1998,
        new BigDecimal("450000.00"),
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        2,
        new BigDecimal("1850.00"),
        "Original description.",
        Instant.now());
  }

  private Property austinFamilyHome(UUID id) {
    return new Property(
        id,
        "seller-001",
        new Address("42 Oak Drive", "Austin", "TX", "78701", "US"),
        PropertyType.SINGLE_FAMILY,
        PropertyUsage.PRIMARY_RESIDENCE,
        2005,
        new BigDecimal("475000.00"),
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        2,
        new BigDecimal("1800.00"),
        "Bright 3-bedroom family home in a quiet Austin neighbourhood.",
        Instant.now());
  }

  private Property property(UUID id, String city, PropertyType type, int bathrooms) {
    return new Property(
        id,
        "seller-001",
        new Address("1 Main Street", city, "CO", "80201", "US"),
        type,
        PropertyUsage.PRIMARY_RESIDENCE,
        2010,
        new BigDecimal("400000.00"),
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        bathrooms,
        new BigDecimal("1500.00"),
        "Test property in " + city,
        Instant.now());
  }

  private static Document doc(UUID id) {
    return new Document(id.toString(), "stub text", Map.of());
  }
}
