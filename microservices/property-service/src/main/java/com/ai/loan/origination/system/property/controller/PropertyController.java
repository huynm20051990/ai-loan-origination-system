package com.ai.loan.origination.system.property.controller;

import com.ai.loan.origination.system.api.core.property.dto.AddPropertyRequest;
import com.ai.loan.origination.system.api.core.property.dto.AddressDto;
import com.ai.loan.origination.system.api.core.property.dto.PageResponse;
import com.ai.loan.origination.system.api.core.property.dto.PropertyResponse;
import com.ai.loan.origination.system.api.core.property.dto.SemanticSearchRequest;
import com.ai.loan.origination.system.api.core.property.dto.SemanticSearchResultResponse;
import com.ai.loan.origination.system.api.core.property.dto.UpdatePropertyRequest;
import com.ai.loan.origination.system.api.core.property.v1.PropertyAPI;
import com.ai.loan.origination.system.property.model.Address;
import com.ai.loan.origination.system.property.model.Property;
import com.ai.loan.origination.system.property.service.PropertyService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.RestController;

/** REST controller implementing the {@link PropertyAPI} contract. */
@RestController
public class PropertyController implements PropertyAPI {

  private final PropertyService service;

  public PropertyController(PropertyService service) {
    this.service = service;
  }

  @Override
  public PropertyResponse addProperty(AddPropertyRequest request) {
    Property property =
        service.add(
            request.sellerId(),
            toAddress(request.address()),
            request.propertyType(),
            request.usage(),
            request.yearBuilt(),
            request.askingPrice(),
            request.ownershipStatus(),
            request.bedrooms(),
            request.bathrooms(),
            request.squareFootage(),
            request.description());
    return toResponse(property);
  }

  @Override
  public PropertyResponse updateProperty(
      UUID propertyId, String sellerId, UpdatePropertyRequest request) {
    Property property =
        service.update(
            propertyId,
            sellerId,
            toAddress(request.address()),
            request.propertyType(),
            request.usage(),
            request.yearBuilt(),
            request.askingPrice(),
            request.ownershipStatus(),
            request.bedrooms(),
            request.bathrooms(),
            request.squareFootage(),
            request.description());
    return toResponse(property);
  }

  @Override
  public PageResponse<PropertyResponse> listAllProperties(int page, int size) {
    var result = service.listAll(page, size);
    return new PageResponse<>(
        result.getContent().stream().map(this::toResponse).toList(),
        result.getNumber(),
        result.getSize(),
        result.getTotalElements(),
        result.getTotalPages());
  }

  @Override
  public PropertyResponse getProperty(UUID propertyId) {
    return toResponse(service.getById(propertyId));
  }

  @Override
  public List<PropertyResponse> listSellerProperties(String sellerId) {
    return service.listBySeller(sellerId).stream().map(this::toResponse).toList();
  }

  @Override
  public void deleteProperty(UUID propertyId) {
    service.delete(propertyId);
  }

  @Override
  public List<SemanticSearchResultResponse> searchProperties(SemanticSearchRequest request) {
    return service.search(request.query(), request.effectiveLimit()).stream()
        .map(
            result -> {
              Property p = result.property();
              return new SemanticSearchResultResponse(
                  p.propertyId(),
                  p.sellerId(),
                  new AddressDto(
                      p.address().street(),
                      p.address().city(),
                      p.address().state(),
                      p.address().zip(),
                      p.address().country()),
                  p.propertyType(),
                  p.usage(),
                  p.ownershipStatus(),
                  p.yearBuilt(),
                  p.askingPrice(),
                  p.bedrooms(),
                  p.bathrooms(),
                  p.squareFootage(),
                  p.description(),
                  p.createdAt(),
                  result.relevanceScore());
            })
        .toList();
  }

  private Address toAddress(AddressDto dto) {
    return new Address(dto.street(), dto.city(), dto.state(), dto.zip(), dto.country());
  }

  private PropertyResponse toResponse(Property p) {
    AddressDto addressDto =
        new AddressDto(
            p.address().street(),
            p.address().city(),
            p.address().state(),
            p.address().zip(),
            p.address().country());
    return new PropertyResponse(
        p.propertyId(),
        p.sellerId(),
        addressDto,
        p.propertyType(),
        p.usage(),
        p.yearBuilt(),
        p.askingPrice(),
        p.ownershipStatus(),
        p.bedrooms(),
        p.bathrooms(),
        p.squareFootage(),
        p.description(),
        p.createdAt());
  }
}
