package com.ai.loan.origination.system.api.core.property.dto;

import jakarta.validation.constraints.NotBlank;

/** Physical address of a property. */
public record AddressDto(
    @NotBlank String street,
    @NotBlank String city,
    @NotBlank String state,
    @NotBlank String zip,
    @NotBlank String country) {}
