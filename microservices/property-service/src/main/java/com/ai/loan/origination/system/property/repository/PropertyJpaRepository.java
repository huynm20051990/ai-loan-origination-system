package com.ai.loan.origination.system.property.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface PropertyJpaRepository extends JpaRepository<PropertyEntity, UUID> {

  List<PropertyEntity> findBySellerId(String sellerId);

  @Modifying
  @Query("DELETE FROM PropertyEntity p WHERE p.id = :id")
  int deletePropertyById(@Param("id") UUID id);
}
