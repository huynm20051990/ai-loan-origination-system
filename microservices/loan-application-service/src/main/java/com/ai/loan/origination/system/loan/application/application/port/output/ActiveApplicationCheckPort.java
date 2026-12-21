package com.ai.loan.origination.system.loan.application.application.port.output;

import java.util.UUID;

/**
 * Outbound port for checking whether a borrower already has an active loan application for a
 * property. Active statuses are: SUBMITTED, ASSESSING, CONDITIONALLY_APPROVED.
 */
@FunctionalInterface
public interface ActiveApplicationCheckPort {

  /**
   * Returns {@code true} if the borrower identified by {@code borrowerSsn} already has an active
   * application for the given property.
   */
  boolean hasActiveApplication(String borrowerSsn, UUID propertyId);
}
