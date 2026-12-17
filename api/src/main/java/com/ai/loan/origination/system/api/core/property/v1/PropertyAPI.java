package com.ai.loan.origination.system.api.core.property.v1;

import com.ai.loan.origination.system.api.core.property.dto.AddPropertyRequest;
import com.ai.loan.origination.system.api.core.property.dto.PropertyResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api/v1")
public interface PropertyAPI {

    @PostMapping("/properties")
    @ResponseStatus(HttpStatus.CREATED)
    PropertyResponse addProperty(@RequestBody @Valid AddPropertyRequest request);

    @GetMapping("/sellers/{sellerId}/properties")
    List<PropertyResponse> listSellerProperties(@PathVariable String sellerId);
}
