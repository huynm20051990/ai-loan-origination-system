package com.ai.loan.origination.system.property.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface PropertyJpaRepository extends JpaRepository<PropertyEntity, UUID> {

    List<PropertyEntity> findBySellerId(String sellerId);
}
