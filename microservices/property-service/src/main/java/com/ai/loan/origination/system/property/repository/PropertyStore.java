package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.Property;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

/**
 * Port for persisting and retrieving {@link com.ai.loan.origination.system.property.model.Property}
 * domain objects.
 */
public interface PropertyStore {

  void save(Property property);

  Optional<Property> findById(UUID propertyId);

  List<Property> findBySellerId(String sellerId);

  Page<Property> findAll(int page, int size);

  /** Deletes the property with the given ID. Returns {@code true} if a row was removed. */
  boolean deleteById(UUID propertyId);

  /** Returns all properties whose IDs are in the given list, in unspecified order. */
  List<Property> findAllByIds(List<UUID> ids);
}
