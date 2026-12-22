package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity mapping to the {@code loan_applications} table. */
@Entity
@Table(name = "loan_applications")
class LoanApplicationEntity {

  @Id private UUID id;

  @Column(nullable = false)
  private String applicationNumber;

  @Column(nullable = false)
  private String borrowerId;

  @Column(nullable = false)
  private String fullName;

  @Column(nullable = false)
  private String email;

  @Nullable private String phone;

  @Column(nullable = false)
  private LocalDate dateOfBirth;

  @Column(nullable = false)
  private String maskedSsn;

  /** Raw SSN retained for active-application duplicate checking. */
  @Column(nullable = false)
  private String borrowerSsn;

  @Column(nullable = false)
  private UUID propertyId;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal loanAmount;

  @Nullable private String loanPurpose;

  @Nullable private String reason;

  @Column(nullable = false)
  private String status;

  @Column(nullable = false)
  private LocalDateTime createdAt;

  @SuppressWarnings("NullAway") // JPA requires a no-arg constructor; fields are set by the ORM
  protected LoanApplicationEntity() {}

  /** Constructs a fully-populated entity for persistence. */
  public LoanApplicationEntity(
      UUID id,
      String applicationNumber,
      String borrowerId,
      String fullName,
      String email,
      @Nullable String phone,
      LocalDate dateOfBirth,
      String maskedSsn,
      String borrowerSsn,
      UUID propertyId,
      BigDecimal loanAmount,
      @Nullable String loanPurpose,
      @Nullable String reason,
      String status,
      LocalDateTime createdAt) {
    this.id = id;
    this.applicationNumber = applicationNumber;
    this.borrowerId = borrowerId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.dateOfBirth = dateOfBirth;
    this.maskedSsn = maskedSsn;
    this.borrowerSsn = borrowerSsn;
    this.propertyId = propertyId;
    this.loanAmount = loanAmount;
    this.loanPurpose = loanPurpose;
    this.reason = reason;
    this.status = status;
    this.createdAt = createdAt;
  }

  /** Returns the unique identifier of this application. */
  public UUID getId() {
    return id;
  }

  /** Returns the unique application number (e.g. APP-2026-A3F1C8). */
  public String getApplicationNumber() {
    return applicationNumber;
  }

  /** Returns the borrower identity (JWT subject) stored at submission time. */
  public String getBorrowerId() {
    return borrowerId;
  }

  /** Returns the borrower's full name. */
  public String getFullName() {
    return fullName;
  }

  /** Returns the borrower's email address. */
  public String getEmail() {
    return email;
  }

  /** Returns the borrower's phone number, or null if not provided. */
  @Nullable
  public String getPhone() {
    return phone;
  }

  /** Returns the borrower's date of birth. */
  public LocalDate getDateOfBirth() {
    return dateOfBirth;
  }

  /** Returns the masked SSN (e.g. ***-**-6789). */
  public String getMaskedSsn() {
    return maskedSsn;
  }

  /** Returns the raw SSN used for duplicate-application checks. */
  public String getBorrowerSsn() {
    return borrowerSsn;
  }

  /** Returns the property ID this application is for. */
  public UUID getPropertyId() {
    return propertyId;
  }

  /** Returns the requested loan amount. */
  public BigDecimal getLoanAmount() {
    return loanAmount;
  }

  /** Returns the loan purpose, or null if not provided. */
  @Nullable
  public String getLoanPurpose() {
    return loanPurpose;
  }

  /** Returns the reason for INELIGIBLE or DENIED status, or null if not applicable. */
  @Nullable
  public String getReason() {
    return reason;
  }

  /** Returns the current status of this application as its string name. */
  public String getStatus() {
    return status;
  }

  /** Returns the timestamp when this application was created. */
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
