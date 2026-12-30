package com.ai.loan.origination.system.api.core.property.v1;

import com.ai.loan.origination.system.api.core.property.dto.AddPropertyRequest;
import com.ai.loan.origination.system.api.core.property.dto.PageResponse;
import com.ai.loan.origination.system.api.core.property.dto.PropertyResponse;
import com.ai.loan.origination.system.api.core.property.dto.SemanticSearchRequest;
import com.ai.loan.origination.system.api.core.property.dto.SemanticSearchResultResponse;
import com.ai.loan.origination.system.api.core.property.dto.UpdatePropertyRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

/** REST contract for the property resource (v1). */
@RequestMapping("/api/v1")
public interface PropertyAPI {

  @PostMapping("/properties")
  @ResponseStatus(HttpStatus.CREATED)
  PropertyResponse addProperty(@RequestBody @Valid AddPropertyRequest request);

  @PutMapping("/properties/{propertyId}")
  PropertyResponse updateProperty(
      @PathVariable UUID propertyId,
      @RequestHeader("X-Seller-Id") String sellerId,
      @RequestBody @Valid UpdatePropertyRequest request);

  @GetMapping("/properties")
  PageResponse<PropertyResponse> listAllProperties(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size);

  @GetMapping("/properties/{propertyId}")
  PropertyResponse getProperty(@PathVariable UUID propertyId);

  @GetMapping("/sellers/{sellerId}/properties")
  List<PropertyResponse> listSellerProperties(@PathVariable String sellerId);

  @DeleteMapping("/properties/{propertyId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteProperty(@PathVariable UUID propertyId);

  @PostMapping("/properties/search")
  List<SemanticSearchResultResponse> searchProperties(
      @RequestBody @Valid SemanticSearchRequest request);
}
