package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.PolicyStoreGatewayPort;
import com.ai.loan.origination.system.assessment.infrastructure.output.persistence.SpringDataLendingPolicyRepository;
import java.util.List;

/**
 * JPA adapter that reads active lending policies from the {@code lending_policy} table in the
 * assessment-service's own PostgreSQL database.
 */
public class PolicyStoreGatewayAdapter implements PolicyStoreGatewayPort {

  private final SpringDataLendingPolicyRepository repository;

  /** Creates the adapter with the given Spring Data repository. */
  public PolicyStoreGatewayAdapter(SpringDataLendingPolicyRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<String> getPolicies() {
    return repository.findByActiveTrue().stream().map(entity -> entity.getStatement()).toList();
  }
}
