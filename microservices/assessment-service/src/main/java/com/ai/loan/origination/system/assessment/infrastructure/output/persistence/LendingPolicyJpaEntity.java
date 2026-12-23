package com.ai.loan.origination.system.assessment.infrastructure.output.persistence;

import jakarta.annotation.Nullable;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** JPA entity for the {@code lending_policy} table. */
@Entity
@Table(name = "lending_policy")
public class LendingPolicyJpaEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Nullable
  private UUID id;

  private String statement;

  private boolean active;

  @SuppressWarnings("NullAway")
  LendingPolicyJpaEntity() {
    // JPA requires a no-arg constructor; fields are set by the ORM
  }

  /** Creates a new policy entity with the given statement and active flag. */
  public LendingPolicyJpaEntity(String statement, boolean active) {
    this.statement = statement;
    this.active = active;
  }

  @Nullable
  public UUID getId() {
    return id;
  }

  public String getStatement() {
    return statement;
  }

  public boolean isActive() {
    return active;
  }
}
