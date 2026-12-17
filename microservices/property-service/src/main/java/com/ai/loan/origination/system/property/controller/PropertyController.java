package com.ai.loan.origination.system.property.controller;

import com.ai.loan.origination.system.api.core.property.dto.AddPropertyRequest;
import com.ai.loan.origination.system.api.core.property.dto.PropertyResponse;
import com.ai.loan.origination.system.api.core.property.v1.PropertyAPI;
import com.ai.loan.origination.system.property.service.PropertyService;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PropertyController implements PropertyAPI {

    private final PropertyService service;

    public PropertyController(PropertyService service) {
        this.service = service;
    }

    @Override
    public PropertyResponse addProperty(AddPropertyRequest request) {
        return service.add(request);
    }

    @Override
    public List<PropertyResponse> listSellerProperties(String sellerId) {
        return service.listBySeller(sellerId);
    }
}
