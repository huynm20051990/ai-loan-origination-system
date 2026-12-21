package com.ai.loan.origination.system.api.core.loan.application.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Lifecycle statuses for a loan application. Serialized as a JSON object with value and
 * displayName.
 */
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ApplicationStatus {
  SUBMITTED("Submitted"),
  ASSESSING("Under Review"),
  INELIGIBLE("Not Eligible"),
  PENDING_APPROVAL("Pending Approval"),
  APPROVED("Approved"),
  DENIED("Declined"),
  CLOSED("Closed");

  private final String displayName;

  ApplicationStatus(String displayName) {
    this.displayName = displayName;
  }

  /** Returns the enum constant name, used as the machine-readable value in API responses. */
  public String getValue() {
    return name();
  }

  /** Returns the human-readable label suitable for display in a UI. */
  public String getDisplayName() {
    return displayName;
  }
}
