package com.ai.loan.origination.system.property.service;

import com.ai.loan.origination.system.api.core.property.dto.OwnershipStatus;
import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import com.ai.loan.origination.system.api.core.property.dto.PropertyUsage;
import com.ai.loan.origination.system.property.model.Address;
import com.ai.loan.origination.system.property.model.Property;
import com.ai.loan.origination.system.property.model.SearchConstraints;
import com.ai.loan.origination.system.property.model.SemanticSearchResult;
import com.ai.loan.origination.system.property.repository.PropertyStore;
import com.ai.loan.origination.system.property.repository.SearchConstraintExtractor;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionTextParser;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for managing property listings. */
@Service
public class PropertyService {

  private final PropertyStore store;
  private final VectorStore vectorStore;
  private final SearchConstraintExtractor constraintExtractor;

  /** Constructs a service with its required collaborators. */
  public PropertyService(
      PropertyStore store, VectorStore vectorStore, SearchConstraintExtractor constraintExtractor) {
    this.store = store;
    this.vectorStore = vectorStore;
    this.constraintExtractor = constraintExtractor;
  }

  /** Validates and persists a new property listing, returning the saved domain object. */
  @Transactional
  public Property add(
      String sellerId,
      Address address,
      PropertyType propertyType,
      PropertyUsage usage,
      Integer yearBuilt,
      BigDecimal askingPrice,
      OwnershipStatus ownershipStatus,
      Integer bedrooms,
      Integer bathrooms,
      BigDecimal squareFootage,
      String description) {
    validateYearBuilt(yearBuilt);
    Property property =
        new Property(
            UUID.randomUUID(),
            sellerId,
            address,
            propertyType,
            usage,
            yearBuilt,
            askingPrice,
            ownershipStatus,
            bedrooms,
            bathrooms,
            squareFootage,
            description,
            Instant.now());
    store.save(property);
    vectorStore.add(
        List.of(
            new Document(
                property.propertyId().toString(), toText(property), toMetadata(property))));
    return property;
  }

  /** Validates, authorises and updates a property listing, returning the updated domain object. */
  public Property update(
      UUID propertyId,
      String sellerId,
      Address address,
      PropertyType propertyType,
      PropertyUsage usage,
      Integer yearBuilt,
      BigDecimal askingPrice,
      OwnershipStatus ownershipStatus,
      Integer bedrooms,
      Integer bathrooms,
      BigDecimal squareFootage,
      String description) {
    validateYearBuilt(yearBuilt);
    Property existing =
        store
            .findById(propertyId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Property " + propertyId + " not found"));
    if (!existing.sellerId().equals(sellerId)) {
      throw new ForbiddenException("Seller " + sellerId + " does not own property " + propertyId);
    }
    Property updated =
        new Property(
            existing.propertyId(),
            existing.sellerId(),
            address,
            propertyType,
            usage,
            yearBuilt,
            askingPrice,
            ownershipStatus,
            bedrooms,
            bathrooms,
            squareFootage,
            description,
            existing.createdAt());
    store.save(updated);
    vectorStore.add(
        List.of(
            new Document(updated.propertyId().toString(), toText(updated), toMetadata(updated))));
    return updated;
  }

  public Page<Property> listAll(int page, int size) {
    return store.findAll(page, size);
  }

  public List<Property> listBySeller(String sellerId) {
    return store.findBySellerId(sellerId);
  }

  /** Returns the property with the given ID, or throws {@link ResourceNotFoundException}. */
  public Property getById(UUID propertyId) {
    return store
        .findById(propertyId)
        .orElseThrow(() -> new ResourceNotFoundException("Property " + propertyId + " not found"));
  }

  /** Permanently removes the property with the given ID from the system. */
  @Transactional
  public void delete(UUID propertyId) {
    if (!store.deleteById(propertyId)) {
      throw new ResourceNotFoundException("Property " + propertyId + " not found");
    }
    vectorStore.delete(List.of(propertyId.toString()));
  }

  /**
   * Returns properties ranked by semantic relevance to the query, filtered by any structured
   * constraints extracted from the query.
   *
   * @param query natural language query
   * @param limit maximum number of results (1–50)
   * @return matching properties ordered by descending relevance score
   */
  public List<SemanticSearchResult> search(String query, int limit) {
    SearchConstraints constraints;
    try {
      constraints = constraintExtractor.extractConstraints(query);
    } catch (Exception ignored) {
      constraints = SearchConstraints.noFilter(query);
    }

    SearchRequest.Builder reqBuilder =
        SearchRequest.builder().query(constraints.semanticQuery()).topK(limit);
    if (constraints.hasFilter()) {
      try {
        Filter.Expression expression =
            new FilterExpressionTextParser().parse(constraints.filterExpression());
        reqBuilder.filterExpression(expression);
      } catch (Exception ignored) {
        // Malformed filter expression from LLM — fall back to pure semantic search
      }
    }

    List<UUID> ids =
        vectorStore.similaritySearch(reqBuilder.build()).stream()
            .map(d -> UUID.fromString(d.getId()))
            .toList();
    if (ids.isEmpty()) {
      return List.of();
    }

    Map<UUID, Property> byId =
        store.findAllByIds(ids).stream().collect(Collectors.toMap(Property::propertyId, p -> p));
    List<SemanticSearchResult> results = new ArrayList<>();
    for (int i = 0; i < ids.size(); i++) {
      Property p = byId.get(ids.get(i));
      if (p != null) {
        results.add(new SemanticSearchResult(p, 1.0f / (i + 1)));
      }
    }
    return results;
  }

  private void validateYearBuilt(Integer yearBuilt) {
    if (yearBuilt > LocalDate.now(ZoneId.systemDefault()).getYear()) {
      throw new InvalidInputException(
          "Year built must not be in the future",
          List.of(new InvalidInputException.FieldError("yearBuilt", "must not be in the future")));
    }
  }

  /**
   * Builds the vector-store metadata map for a property. Keys and string values match the field
   * names and case conventions declared in the prompt template so that LLM-generated filter
   * expressions can be applied directly against stored documents.
   */
  private static Map<String, Object> toMetadata(Property property) {
    Map<String, Object> metadata = new HashMap<>();
    metadata.put("city", property.address().city().toLowerCase());
    metadata.put("state", property.address().state().toLowerCase());
    metadata.put("street", property.address().street().toLowerCase());
    metadata.put("country", property.address().country().toLowerCase());
    metadata.put("price", property.askingPrice().doubleValue());
    metadata.put("beds", property.bedrooms());
    metadata.put("baths", property.bathrooms());
    metadata.put("sqft", property.squareFootage().doubleValue());
    metadata.put("status", property.ownershipStatus().name().toLowerCase());
    metadata.put("propertyType", property.propertyType().name().toLowerCase());
    return metadata;
  }

  private static String toText(Property property) {
    return property.propertyType().name().replace("_", " ").toLowerCase()
        + " "
        + property.usage().name().replace("_", " ").toLowerCase()
        + " at "
        + property.address().street()
        + ", "
        + property.address().city()
        + ", "
        + property.address().state()
        + ". "
        + property.bedrooms()
        + " bedrooms, "
        + property.bathrooms()
        + " bathrooms, "
        + property.squareFootage().toPlainString()
        + " sqft, built "
        + property.yearBuilt()
        + ". "
        + property.description();
  }
}
