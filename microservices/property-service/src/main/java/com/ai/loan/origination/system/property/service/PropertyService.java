package com.ai.loan.origination.system.property.service;

import com.ai.loan.origination.system.api.core.property.dto.AddPropertyRequest;
import com.ai.loan.origination.system.api.core.property.dto.PropertyResponse;
import com.ai.loan.origination.system.property.model.Property;
import com.ai.loan.origination.system.property.repository.PropertyStore;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PropertyService {

    private final PropertyStore store;

    public PropertyService(PropertyStore store) {
        this.store = store;
    }

    public PropertyResponse add(AddPropertyRequest request) {
        if (request.yearBuilt() > LocalDate.now().getYear()) {
            throw new InvalidInputException("Year built must not be in the future",
                    List.of(new InvalidInputException.FieldError("yearBuilt", "must not be in the future")));
        }
        Property property = new Property(
                UUID.randomUUID(),
                request.sellerId(),
                request.address(),
                request.propertyType(),
                request.usage(),
                request.yearBuilt(),
                request.askingPrice(),
                request.ownershipStatus(),
                request.bedrooms(),
                request.bathrooms(),
                request.squareFootage(),
                request.description(),
                Instant.now()
        );
        store.save(property);
        return toResponse(property);
    }

    public List<PropertyResponse> listBySeller(String sellerId) {
        return store.findBySellerId(sellerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private PropertyResponse toResponse(Property p) {
        return new PropertyResponse(
                p.propertyId(),
                p.sellerId(),
                p.address(),
                p.propertyType(),
                p.usage(),
                p.yearBuilt(),
                p.askingPrice(),
                p.ownershipStatus(),
                p.bedrooms(),
                p.bathrooms(),
                p.squareFootage(),
                p.description(),
                p.createdAt()
        );
    }
}
