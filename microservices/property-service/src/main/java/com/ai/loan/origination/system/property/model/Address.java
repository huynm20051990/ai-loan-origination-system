package com.ai.loan.origination.system.property.model;

/** Domain value object representing a physical address. */
public record Address(String street, String city, String state, String zip, String country) {}
