package com.ai.loan.origination.system.api.core.property.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One entry in a semantic property search result, including a similarity score. */
public record SemanticSearchResultResponse(
    UUID propertyId,
    String sellerId,
    AddressDto address,
    PropertyType propertyType,
    PropertyUsage usage,
    OwnershipStatus ownershipStatus,
    Integer yearBuilt,
    BigDecimal askingPrice,
    int bedrooms,
    int bathrooms,
    BigDecimal squareFootage,
    String description,
    Instant createdAt,
    float relevanceScore) {}
