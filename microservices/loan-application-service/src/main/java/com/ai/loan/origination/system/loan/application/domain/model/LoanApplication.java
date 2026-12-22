package com.ai.loan.origination.system.loan.application.domain.model;

import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Domain model representing a borrower's loan application. */
public class LoanApplication {

  private static final Set<LoanApplicationStatus> REASON_REQUIRED =
      Set.of(LoanApplicationStatus.INELIGIBLE, LoanApplicationStatus.DENIED);

  private static final Map<LoanApplicationStatus, Set<LoanApplicationStatus>> ALLOWED_TRANSITIONS =
      Map.of(
          LoanApplicationStatus.SUBMITTED,
          Set.of(LoanApplicationStatus.ASSESSING),
          LoanApplicationStatus.ASSESSING,
          Set.of(LoanApplicationStatus.PENDING_APPROVAL, LoanApplicationStatus.INELIGIBLE),
          LoanApplicationStatus.PENDING_APPROVAL,
          Set.of(LoanApplicationStatus.APPROVED, LoanApplicationStatus.DENIED));

  private final UUID id;
  private final String applicationNumber;
  private final String borrowerId;
  private final String fullName;
  private final String email;
  @Nullable private final String phone;
  private final LocalDate dateOfBirth;
  private final String ssn;
  private final String maskedSsn;
  private final UUID propertyId;
  private final BigDecimal loanAmount;
  @Nullable private final String loanPurpose;
  @Nullable private final String reason;
  private final LoanApplicationStatus status;
  private final LocalDateTime createdAt;

  /** Creates a new loan application in SUBMITTED status. */
  public LoanApplication(
      String borrowerId,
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
    this.applicationNumber = generateApplicationNumber();
    this.borrowerId = borrowerId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.dateOfBirth = dateOfBirth;
    this.ssn = ssn;
    this.maskedSsn = maskSsn(ssn);
    this.propertyId = propertyId;
    this.loanAmount = loanAmount;
    this.loanPurpose = loanPurpose;
    this.reason = null;
    this.status = LoanApplicationStatus.SUBMITTED;
    this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
  }

  /** Reconstitutes a LoanApplication from persisted data, bypassing creation-time validation. */
  public static LoanApplication reconstitute(
      UUID id,
      String applicationNumber,
      String fullName,
      String email,
      @Nullable String phone,
      LocalDate dateOfBirth,
      String maskedSsn,
      String rawSsn,
      String borrowerId,
      UUID propertyId,
      BigDecimal loanAmount,
      @Nullable String loanPurpose,
      @Nullable String reason,
      LoanApplicationStatus status,
      LocalDateTime createdAt) {
    return new LoanApplication(
        id,
        applicationNumber,
        borrowerId,
        fullName,
        email,
        phone,
        dateOfBirth,
        maskedSsn,
        rawSsn,
        propertyId,
        loanAmount,
        loanPurpose,
        reason,
        status,
        createdAt);
  }

  private LoanApplication(
      UUID id,
      String applicationNumber,
      String borrowerId,
      String fullName,
      String email,
      @Nullable String phone,
      LocalDate dateOfBirth,
      String maskedSsn,
      String rawSsn,
      UUID propertyId,
      BigDecimal loanAmount,
      @Nullable String loanPurpose,
      @Nullable String reason,
      LoanApplicationStatus status,
      LocalDateTime createdAt) {
    this.id = id;
    this.applicationNumber = applicationNumber;
    this.borrowerId = borrowerId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.dateOfBirth = dateOfBirth;
    this.ssn = rawSsn;
    this.maskedSsn = maskedSsn;
    this.propertyId = propertyId;
    this.loanAmount = loanAmount;
    this.loanPurpose = loanPurpose;
    this.reason = reason;
    this.status = status;
    this.createdAt = createdAt;
  }

  private static String generateApplicationNumber() {
    int year = LocalDate.now(ZoneOffset.UTC).getYear();
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    return "APP-" + year + "-" + suffix;
  }

  private static String maskSsn(String ssn) {
    return "***-**-" + ssn.substring(ssn.length() - 4);
  }

  /** Returns the unique identifier of this application. */
  public UUID getId() {
    return id;
  }

  /** Returns the unique application number (e.g. APP-2026-A3F1C8). */
  public String getApplicationNumber() {
    return applicationNumber;
  }

  /** Returns the borrower's identity — the JWT subject UUID from submission time. */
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

  /** Returns the reason for INELIGIBLE or DENIED status, or null if not applicable. */
  @Nullable
  public String getReason() {
    return reason;
  }

  /** Returns the current status of the application. */
  public LoanApplicationStatus getStatus() {
    return status;
  }

  /** Returns the timestamp when the application was created. */
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  /**
   * Returns a new LoanApplication with the given status, enforcing the workflow state machine.
   *
   * @throws InvalidStateTransitionException if the transition is not permitted, or if a reason is
   *     required but not provided
   */
  public LoanApplication transitionTo(LoanApplicationStatus targetStatus, @Nullable String reason) {
    Set<LoanApplicationStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(this.status, Set.of());
    if (!allowed.contains(targetStatus)) {
      throw new InvalidStateTransitionException(
          "Invalid status transition from " + this.status + " to " + targetStatus);
    }
    if (REASON_REQUIRED.contains(targetStatus) && (reason == null || reason.isBlank())) {
      throw new InvalidStateTransitionException(
          "A reason is required when transitioning to " + targetStatus);
    }
    String storedReason = REASON_REQUIRED.contains(targetStatus) ? reason : null;
    return reconstitute(
        id,
        applicationNumber,
        fullName,
        email,
        phone,
        dateOfBirth,
        maskedSsn,
        ssn,
        borrowerId,
        propertyId,
        loanAmount,
        loanPurpose,
        storedReason,
        targetStatus,
        createdAt);
  }
}
