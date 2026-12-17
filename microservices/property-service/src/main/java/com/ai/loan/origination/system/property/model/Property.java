package com.ai.loan.origination.system.property.model;

import com.ai.loan.origination.system.api.core.property.dto.AddressDto;
import com.ai.loan.origination.system.api.core.property.dto.OwnershipStatus;
import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import com.ai.loan.origination.system.api.core.property.dto.PropertyUsage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Property(
        UUID propertyId,
        String sellerId,
        AddressDto address,
        PropertyType propertyType,
        PropertyUsage usage,
        Integer yearBuilt,
        BigDecimal askingPrice,
        OwnershipStatus ownershipStatus,
        Integer bedrooms,
        Integer bathrooms,
        BigDecimal squareFootage,
        String description,
        Instant createdAt
) {}
