package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.Property;

import java.util.List;

public interface PropertyStore {

    void save(Property property);

    List<Property> findBySellerId(String sellerId);
}
