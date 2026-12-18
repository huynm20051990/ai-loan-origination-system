package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.Address;
import com.ai.loan.origination.system.property.model.Property;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class PropertyStoreImpl implements PropertyStore {

    private final PropertyJpaRepository jpaRepository;

    PropertyStoreImpl(PropertyJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Property property) {
        Address a = property.address();
        jpaRepository.save(new PropertyEntity(
                property.propertyId(),
                property.sellerId(),
                a.street(), a.city(), a.state(), a.zip(), a.country(),
                property.propertyType(),
                property.usage(),
                property.yearBuilt(),
                property.askingPrice(),
                property.ownershipStatus(),
                property.bedrooms(),
                property.bathrooms(),
                property.squareFootage(),
                property.description(),
                property.createdAt()
        ));
    }

    @Override
    public Optional<Property> findById(UUID propertyId) {
        return jpaRepository.findById(propertyId).map(this::toProperty);
    }

    @Override
    public List<Property> findBySellerId(String sellerId) {
        return jpaRepository.findBySellerId(sellerId).stream()
                .map(this::toProperty)
                .toList();
    }

    private Property toProperty(PropertyEntity e) {
        return new Property(
                e.getId(),
                e.getSellerId(),
                new Address(e.getStreet(), e.getCity(), e.getState(), e.getZip(), e.getCountry()),
                e.getPropertyType(),
                e.getUsage(),
                e.getYearBuilt(),
                e.getAskingPrice(),
                e.getOwnershipStatus(),
                e.getBedrooms(),
                e.getBathrooms(),
                e.getSquareFootage(),
                e.getDescription(),
                e.getCreatedAt()
        );
    }
}
