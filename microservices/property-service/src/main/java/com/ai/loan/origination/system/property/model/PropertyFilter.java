package com.ai.loan.origination.system.property.model;

import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import java.util.Optional;

/**
 * Represents the structured constraints extracted from a natural language search query. Each field
 * is optional; a present value means the constraint must be satisfied by a matching property.
 */
public record PropertyFilter(
    Optional<String> city, Optional<PropertyType> propertyType, Optional<Integer> minBathrooms) {

  /** Returns a filter with no constraints — all properties will match. */
  public static PropertyFilter empty() {
    return new PropertyFilter(Optional.empty(), Optional.empty(), Optional.empty());
  }

  /**
   * Returns {@code true} if the given property satisfies all constraints in this filter.
   *
   * <p>The property must match every present constraint:
   *
   * <ul>
   *   <li>If {@code city} is present, the property's city must match (case-insensitive).
   *   <li>If {@code propertyType} is present, the property's type must be equal.
   *   <li>If {@code minBathrooms} is present, the property's bathrooms must be >= the minimum.
   * </ul>
   *
   * @param property the property to test against this filter
   * @return {@code true} if all constraints are satisfied, {@code false} otherwise
   */
  public boolean matches(Property property) {
    if (city.isPresent() && !city.get().equalsIgnoreCase(property.address().city())) {
      return false;
    }
    if (propertyType.isPresent() && !propertyType.get().equals(property.propertyType())) {
      return false;
    }
    if (minBathrooms.isPresent() && property.bathrooms() < minBathrooms.get()) {
      return false;
    }
    return true;
  }
}
