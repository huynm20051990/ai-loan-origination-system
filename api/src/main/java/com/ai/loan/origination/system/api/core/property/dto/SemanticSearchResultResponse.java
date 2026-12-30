package com.ai.loan.origination.system.api.core.property.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** One entry in a semantic property search result, including a similarity score. */
public record SemanticSearchResultResponse(
    UUID propertyId,
    AddressDto address,
    PropertyType propertyType,
    PropertyUsage usage,
    BigDecimal askingPrice,
    int bedrooms,
    int bathrooms,
    float relevanceScore) {}
