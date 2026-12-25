package com.ai.loan.origination.system.loan.application.service;

import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.APPROVED;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.ASSESSING;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.DENIED;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.INELIGIBLE;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.PENDING_APPROVAL;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.SUBMITTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Unit tests for LoanApplication status transition logic. */
@DisplayName("LoanApplication status transitions")
class LoanApplicationTransitionTest {

  @ParameterizedTest(name = "The one where {0} is accepted")
  @MethodSource("validTransitions")
  @DisplayName("Must only allow transitions defined in the workflow state machine — valid")
  void validTransitionUpdatesStatus(
      String description, LoanApplicationStatus from, LoanApplicationStatus to) {
    LoanApplication app = applicationWithStatus(from);

    LoanApplication updated = app.transitionTo(to, null);

    assertThat(updated.getStatus()).isEqualTo(to);
  }

  @ParameterizedTest(name = "The one where {0} is rejected")
  @MethodSource("invalidTransitions")
  @DisplayName("Must only allow transitions defined in the workflow state machine — invalid")
  void invalidTransitionThrows(
      String description, LoanApplicationStatus from, LoanApplicationStatus to) {
    LoanApplication app = applicationWithStatus(from);

    assertThatThrownBy(() -> app.transitionTo(to, null))
        .isInstanceOf(InvalidStateTransitionException.class)
        .hasMessageContaining(from.name())
        .hasMessageContaining(to.name());
  }

  @Nested
  @DisplayName("Must require a reason when transitioning to INELIGIBLE")
  class IneligibleRequiresReason {

    @Test
    @DisplayName(
        "The one where ASSESSING → INELIGIBLE with reason is accepted and reason is stored")
    void ineligibleWithReasonIsAccepted() {
      LoanApplication app = applicationWithStatus(ASSESSING);

      LoanApplication updated = app.transitionTo(INELIGIBLE, "DTI exceeds 50%");

      assertThat(updated.getStatus()).isEqualTo(INELIGIBLE);
      assertThat(updated.getReason()).isEqualTo("DTI exceeds 50%");
    }

    @Test
    @DisplayName("The one where ASSESSING → INELIGIBLE without a reason is rejected")
    void ineligibleWithoutReasonIsRejected() {
      LoanApplication app = applicationWithStatus(ASSESSING);

      assertThatThrownBy(() -> app.transitionTo(INELIGIBLE, null))
          .isInstanceOf(InvalidStateTransitionException.class)
          .hasMessageContaining("reason");
    }
  }

  @Nested
  @DisplayName("Must require a reason when transitioning to DENIED")
  class DeniedRequiresReason {

    @Test
    @DisplayName(
        "The one where PENDING_APPROVAL → DENIED with reason is accepted and reason is stored")
    void deniedWithReasonIsAccepted() {
      LoanApplication app = applicationWithStatus(PENDING_APPROVAL);

      LoanApplication updated = app.transitionTo(DENIED, "Incomplete collateral documentation");

      assertThat(updated.getStatus()).isEqualTo(DENIED);
      assertThat(updated.getReason()).isEqualTo("Incomplete collateral documentation");
    }

    @Test
    @DisplayName("The one where PENDING_APPROVAL → DENIED without a reason is rejected")
    void deniedWithoutReasonIsRejected() {
      LoanApplication app = applicationWithStatus(PENDING_APPROVAL);

      assertThatThrownBy(() -> app.transitionTo(DENIED, null))
          .isInstanceOf(InvalidStateTransitionException.class)
          .hasMessage("reason is required when transitioning to DENIED");
    }
  }

  @Nested
  @DisplayName("Must silently ignore the reason field for transitions that do not require it")
  class ReasonSilentlyIgnoredForOtherTransitions {

    @Test
    @DisplayName(
        "The one where SUBMITTED → ASSESSING includes a reason — transition accepted,"
            + " reason discarded")
    void extraReasonIsDiscardedOnNonRequiringTransition() {
      LoanApplication app = applicationWithStatus(SUBMITTED);

      LoanApplication updated = app.transitionTo(ASSESSING, "Starting review");

      assertThat(updated.getStatus()).isEqualTo(ASSESSING);
      assertThat(updated.getReason()).isNull();
    }
  }

  @Nested
  @DisplayName("Must carry the raw SSN through status transitions for assessment-service access")
  class RawSsnPreservedAfterTransition {

    @Test
    @DisplayName(
        "The one where SUBMITTED → ASSESSING — raw SSN is preserved in the transitioned application")
    void rawSsnIsPreservedAfterSubmittedToAssessingTransition() {
      LoanApplication submitted = applicationWithRawSsn(SUBMITTED, "123-45-6789");

      LoanApplication assessing = submitted.transitionTo(ASSESSING, null);

      assertThat(assessing.getSsn()).isEqualTo("123-45-6789");
    }

    private static LoanApplication applicationWithRawSsn(
        LoanApplicationStatus status, String rawSsn) {
      return LoanApplication.reconstitute(
          UUID.randomUUID(),
          "APP-2026-A3F1C8",
          "Jane Doe",
          "jane@example.com",
          null,
          LocalDate.of(1985, 3, 15),
          "***-**-" + rawSsn.substring(rawSsn.length() - 4),
          rawSsn,
          "borrower-id",
          UUID.randomUUID(),
          new BigDecimal("350000.00"),
          null,
          null,
          status,
          LocalDateTime.now(ZoneOffset.UTC));
    }
  }

  static Stream<Arguments> validTransitions() {
    return Stream.of(
        Arguments.of("SUBMITTED → ASSESSING", SUBMITTED, ASSESSING),
        Arguments.of("ASSESSING → PENDING_APPROVAL", ASSESSING, PENDING_APPROVAL),
        Arguments.of("PENDING_APPROVAL → APPROVED", PENDING_APPROVAL, APPROVED));
  }

  static Stream<Arguments> invalidTransitions() {
    return Stream.of(
        Arguments.of("SUBMITTED → APPROVED (skips steps)", SUBMITTED, APPROVED),
        Arguments.of("APPROVED → ASSESSING (reversal)", APPROVED, ASSESSING),
        Arguments.of(
            "INELIGIBLE → PENDING_APPROVAL (terminal status)", INELIGIBLE, PENDING_APPROVAL));
  }

  private static LoanApplication applicationWithStatus(LoanApplicationStatus status) {
    return LoanApplication.reconstitute(
        UUID.randomUUID(),
        "APP-2026-A3F1C8",
        "Jane Doe",
        "jane@example.com",
        null,
        LocalDate.of(1985, 3, 15),
        "***-**-6789",
        "***-**-6789",
        "borrower-id",
        UUID.randomUUID(),
        new BigDecimal("350000.00"),
        null,
        null,
        status,
        LocalDateTime.now(ZoneOffset.UTC));
  }
}
