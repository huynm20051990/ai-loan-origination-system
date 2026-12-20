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
import com.ai.loan.origination.system.property.repository.PropertyStore;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Property service")
class PropertyServiceTest {

  @Mock private PropertyStore store;

  private PropertyService service;

  private static final Address DEFAULT_ADDRESS =
      new Address("123 Maple Street", "Springfield", "IL", "62701", "US");

  @BeforeEach
  void setUp() {
    service = new PropertyService(store);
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
}
