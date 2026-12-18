package com.ai.loan.origination.system.api.core.property.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Response body representing a property listing. */
public record PropertyResponse(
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
    Instant createdAt) {}
