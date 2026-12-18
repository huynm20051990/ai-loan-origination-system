package com.ai.loan.origination.system.property.model;

public record Address(
        String street,
        String city,
        String state,
        String zip,
        String country
) {}
