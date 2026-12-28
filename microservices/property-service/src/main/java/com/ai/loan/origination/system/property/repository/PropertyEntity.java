package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.api.core.property.dto.OwnershipStatus;
import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import com.ai.loan.origination.system.api.core.property.dto.PropertyUsage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** JPA entity mapping to the {@code properties} table. */
@Entity
@Table(name = "properties")
class PropertyEntity {

  @Id private UUID id;

  @Column(nullable = false)
  private String sellerId;

  private String street;
  private String city;
  private String state;
  private String zip;
  private String country;

  @Enumerated(EnumType.STRING)
  private PropertyType propertyType;

  @Enumerated(EnumType.STRING)
  private PropertyUsage usage;

  private Integer yearBuilt;

  @Column(precision = 19, scale = 2)
  private BigDecimal askingPrice;

  @Enumerated(EnumType.STRING)
  private OwnershipStatus ownershipStatus;

  private Integer bedrooms;
  private Integer bathrooms;

  @Column(precision = 10, scale = 2)
  private BigDecimal squareFootage;

  @Column(columnDefinition = "TEXT")
  private String description;

  private Instant createdAt;

  @SuppressWarnings("NullAway") // JPA requires a no-arg constructor; fields are set by the ORM
  protected PropertyEntity() {}

  /** Constructs a fully-populated entity for persistence. */
  public PropertyEntity(
      UUID id,
      String sellerId,
      String street,
      String city,
      String state,
      String zip,
      String country,
      PropertyType propertyType,
      PropertyUsage usage,
      Integer yearBuilt,
      BigDecimal askingPrice,
      OwnershipStatus ownershipStatus,
      Integer bedrooms,
      Integer bathrooms,
      BigDecimal squareFootage,
      String description,
      Instant createdAt) {
    this.id = id;
    this.sellerId = sellerId;
    this.street = street;
    this.city = city;
    this.state = state;
    this.zip = zip;
    this.country = country;
    this.propertyType = propertyType;
    this.usage = usage;
    this.yearBuilt = yearBuilt;
    this.askingPrice = askingPrice;
    this.ownershipStatus = ownershipStatus;
    this.bedrooms = bedrooms;
    this.bathrooms = bathrooms;
    this.squareFootage = squareFootage;
    this.description = description;
    this.createdAt = createdAt;
  }

  public UUID getId() {
    return id;
  }

  public String getSellerId() {
    return sellerId;
  }

  public String getStreet() {
    return street;
  }

  public String getCity() {
    return city;
  }

  public String getState() {
    return state;
  }

  public String getZip() {
    return zip;
  }

  public String getCountry() {
    return country;
  }

  public PropertyType getPropertyType() {
    return propertyType;
  }

  public PropertyUsage getUsage() {
    return usage;
  }

  public Integer getYearBuilt() {
    return yearBuilt;
  }

  public BigDecimal getAskingPrice() {
    return askingPrice;
  }

  public OwnershipStatus getOwnershipStatus() {
    return ownershipStatus;
  }

  public Integer getBedrooms() {
    return bedrooms;
  }

  public Integer getBathrooms() {
    return bathrooms;
  }

  public BigDecimal getSquareFootage() {
    return squareFootage;
  }

  public String getDescription() {
    return description;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
