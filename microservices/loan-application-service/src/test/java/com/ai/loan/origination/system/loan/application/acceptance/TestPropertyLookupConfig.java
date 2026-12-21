package com.ai.loan.origination.system.loan.application.acceptance;

import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.PropertyLookupPort;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub ports for acceptance tests.
 *
 * <ul>
 *   <li>Only {@link #KNOWN_PROPERTY_ID} is recognised as an existing property.
 *   <li>Only {@link #SSN_WITH_ACTIVE_APP} is treated as having an active application.
 * </ul>
 */
@TestConfiguration
class TestPropertyLookupConfig {

  static final UUID KNOWN_PROPERTY_ID = UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");

  /** SSN that simulates a borrower who already has an active application. */
  static final String SSN_WITH_ACTIVE_APP = "999-99-9999";

  @Bean
  PropertyLookupPort propertyLookupPort() {
    return propertyId -> KNOWN_PROPERTY_ID.equals(propertyId);
  }

  @Bean
  ActiveApplicationCheckPort activeApplicationCheckPort() {
    return (borrowerSsn, propertyId) -> SSN_WITH_ACTIVE_APP.equals(borrowerSsn);
  }
}
