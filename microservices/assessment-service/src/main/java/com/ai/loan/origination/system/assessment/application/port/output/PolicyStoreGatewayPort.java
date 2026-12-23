package com.ai.loan.origination.system.assessment.application.port.output;

import java.util.List;

/** Output port for querying the internal lending policy store. */
public interface PolicyStoreGatewayPort {

  /** Returns all currently active lending policies as human-readable statements. */
  List<String> getPolicies();
}
