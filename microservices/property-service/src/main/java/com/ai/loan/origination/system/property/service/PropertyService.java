package com.ai.loan.origination.system.property.service;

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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for managing property listings. */
@Service
public class PropertyService {

  private final PropertyStore store;

  public PropertyService(PropertyStore store) {
    this.store = store;
  }

  /** Validates and persists a new property listing, returning the saved domain object. */
  public Property add(
      String sellerId,
      Address address,
      PropertyType propertyType,
      PropertyUsage usage,
      Integer yearBuilt,
      BigDecimal askingPrice,
      OwnershipStatus ownershipStatus,
      Integer bedrooms,
      Integer bathrooms,
      BigDecimal squareFootage,
      String description) {
    validateYearBuilt(yearBuilt);
    Property property =
        new Property(
            UUID.randomUUID(),
            sellerId,
            address,
            propertyType,
            usage,
            yearBuilt,
            askingPrice,
            ownershipStatus,
            bedrooms,
            bathrooms,
            squareFootage,
            description,
            Instant.now());
    store.save(property);
    return property;
  }

  /** Validates, authorises and updates a property listing, returning the updated domain object. */
  public Property update(
      UUID propertyId,
      String sellerId,
      Address address,
      PropertyType propertyType,
      PropertyUsage usage,
      Integer yearBuilt,
      BigDecimal askingPrice,
      OwnershipStatus ownershipStatus,
      Integer bedrooms,
      Integer bathrooms,
      BigDecimal squareFootage,
      String description) {
    validateYearBuilt(yearBuilt);
    Property existing =
        store
            .findById(propertyId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Property " + propertyId + " not found"));
    if (!existing.sellerId().equals(sellerId)) {
      throw new ForbiddenException("Seller " + sellerId + " does not own property " + propertyId);
    }
    Property updated =
        new Property(
            existing.propertyId(),
            existing.sellerId(),
            address,
            propertyType,
            usage,
            yearBuilt,
            askingPrice,
            ownershipStatus,
            bedrooms,
            bathrooms,
            squareFootage,
            description,
            existing.createdAt());
    store.save(updated);
    return updated;
  }

  public Page<Property> listAll(int page, int size) {
    return store.findAll(page, size);
  }

  public List<Property> listBySeller(String sellerId) {
    return store.findBySellerId(sellerId);
  }

  /** Returns the property with the given ID, or throws {@link ResourceNotFoundException}. */
  public Property getById(UUID propertyId) {
    return store
        .findById(propertyId)
        .orElseThrow(() -> new ResourceNotFoundException("Property " + propertyId + " not found"));
  }

  /** Permanently removes the property with the given ID from the system. */
  @Transactional
  public void delete(UUID propertyId) {
    if (!store.deleteById(propertyId)) {
      throw new ResourceNotFoundException("Property " + propertyId + " not found");
    }
  }

  private void validateYearBuilt(Integer yearBuilt) {
    if (yearBuilt > LocalDate.now(ZoneId.systemDefault()).getYear()) {
      throw new InvalidInputException(
          "Year built must not be in the future",
          List.of(new InvalidInputException.FieldError("yearBuilt", "must not be in the future")));
    }
  }
}
