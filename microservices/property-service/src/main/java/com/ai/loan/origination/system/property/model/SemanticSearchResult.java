package com.ai.loan.origination.system.property.model;

/** A property returned by a semantic search, paired with its similarity score. */
public record SemanticSearchResult(Property property, float relevanceScore) {}
