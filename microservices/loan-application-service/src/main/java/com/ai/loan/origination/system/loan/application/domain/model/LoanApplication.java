package com.ai.loan.origination.system.loan.application.domain.model;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Domain model representing a borrower's loan application. */
public class LoanApplication {

  private final UUID id;
  private final UUID applicationNumber;
  private final String fullName;
  private final String email;
  @Nullable private final String phone;
  private final LocalDate dateOfBirth;
  private final String ssn;
  private final String maskedSsn;
  private final UUID propertyId;
  private final BigDecimal loanAmount;
  @Nullable private final String loanPurpose;
  private final ApplicationStatus status;
  private final LocalDateTime createdAt;

  /** Creates a new loan application in SUBMITTED status. */
  public LoanApplication(
      String fullName,
      String email,
      @Nullable String phone,
      LocalDate dateOfBirth,
      String ssn,
      UUID propertyId,
      BigDecimal loanAmount,
      @Nullable String loanPurpose) {
    if (LocalDate.now(ZoneOffset.UTC).isBefore(dateOfBirth.plusYears(18))) {
      throw new InvalidInputException(
          "Borrower must be at least 18 years old",
          List.of(
              new InvalidInputException.FieldError(
                  "dateOfBirth", "Borrower must be at least 18 years old at submission time")));
    }
    this.id = UUID.randomUUID();
    this.applicationNumber = UUID.randomUUID();
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.dateOfBirth = dateOfBirth;
    this.ssn = ssn;
    this.maskedSsn = maskSsn(ssn);
    this.propertyId = propertyId;
    this.loanAmount = loanAmount;
    this.loanPurpose = loanPurpose;
    this.status = ApplicationStatus.SUBMITTED;
    this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
  }

  private static String maskSsn(String ssn) {
    return "***-**-" + ssn.substring(ssn.length() - 4);
  }

  /** Returns the unique identifier of this application. */
  public UUID getId() {
    return id;
  }

  /** Returns the unique application number. */
  public UUID getApplicationNumber() {
    return applicationNumber;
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

  /** Returns the raw SSN, retained for persistence and duplicate-check use by output adapters. */
  public String getSsn() {
    return ssn;
  }

  /** Returns the masked SSN (e.g. ***-**-6789) for use in API responses. */
  public String getMaskedSsn() {
    return maskedSsn;
  }

  /** Returns the ID of the property this application is for. */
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

  /** Returns the current status of the application. */
  public ApplicationStatus getStatus() {
    return status;
  }

  /** Returns the timestamp when the application was created. */
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
