package com.ai.loan.origination.system.property.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PropertyJpaRepository extends JpaRepository<PropertyEntity, UUID> {

  List<PropertyEntity> findBySellerId(String sellerId);
}
