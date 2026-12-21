package com.ai.loan.origination.system.loan.application.application.port.output;

import java.util.UUID;

/** Outbound port for checking whether a property exists in the system. */
@FunctionalInterface
public interface PropertyLookupPort {

  /** Returns {@code true} if a property with the given ID exists, {@code false} otherwise. */
  boolean exists(UUID propertyId);
}
