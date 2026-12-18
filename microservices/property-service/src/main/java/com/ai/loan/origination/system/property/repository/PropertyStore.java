package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.Property;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyStore {

    void save(Property property);

    Optional<Property> findById(UUID propertyId);

    List<Property> findBySellerId(String sellerId);
}
