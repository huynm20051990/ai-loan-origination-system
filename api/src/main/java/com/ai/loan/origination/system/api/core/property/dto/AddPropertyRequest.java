package com.ai.loan.origination.system.api.core.property.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Request body for adding a new property listing. */
public record AddPropertyRequest(
    @NotBlank String sellerId,
    @NotNull @Valid AddressDto address,
    @NotNull PropertyType propertyType,
    @NotNull PropertyUsage usage,
    @NotNull Integer yearBuilt,
    @NotNull @Positive BigDecimal askingPrice,
    @NotNull OwnershipStatus ownershipStatus,
    @NotNull Integer bedrooms,
    @NotNull Integer bathrooms,
    @NotNull BigDecimal squareFootage,
    @NotBlank @Size(max = 2000) String description) {}
