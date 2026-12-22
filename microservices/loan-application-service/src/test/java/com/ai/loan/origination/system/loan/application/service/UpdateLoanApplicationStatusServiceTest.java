package com.ai.loan.origination.system.loan.application.service;

import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.ASSESSING;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.PENDING_APPROVAL;
import static com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus.SUBMITTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ai.loan.origination.system.loan.application.application.port.input.UpdateStatusResult;
import com.ai.loan.origination.system.loan.application.application.service.UpdateLoanApplicationStatusService;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for UpdateLoanApplicationStatusService business rules. */
@DisplayName("UpdateLoanApplicationStatusService")
class UpdateLoanApplicationStatusServiceTest {

  private static final UUID APPLICATION_ID =
      UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

  @Test
  @DisplayName("The one where the application does not exist — throws ResourceNotFoundException")
  void throwsNotFoundWhenApplicationDoesNotExist() {
    UpdateLoanApplicationStatusService service =
        new UpdateLoanApplicationStatusService(id -> Optional.empty(), app -> {});

    assertThatThrownBy(() -> service.updateStatus(APPLICATION_ID, ASSESSING, null))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining(APPLICATION_ID.toString());
  }

  @Test
  @DisplayName(
      "The one where SUBMITTED → ASSESSING is requested — save is called and"
          + " SubmittedToAssessing result is returned")
  void submittedToAssessingReturnsBorrowerProfileVariantAndSaves() {
    List<LoanApplication> saved = new ArrayList<>();
    UpdateLoanApplicationStatusService service =
        new UpdateLoanApplicationStatusService(
            id -> Optional.of(applicationWithStatus(SUBMITTED)), saved::add);

    UpdateStatusResult result = service.updateStatus(APPLICATION_ID, ASSESSING, null);

    assertThat(result).isInstanceOf(UpdateStatusResult.SubmittedToAssessing.class);
    assertThat(result.application().getStatus()).isEqualTo(ASSESSING);
    assertThat(saved).hasSize(1);
    assertThat(saved.get(0).getStatus()).isEqualTo(ASSESSING);
  }

  @Test
  @DisplayName(
      "The one where ASSESSING → PENDING_APPROVAL is requested — StatusAdvanced result is returned")
  void nonSubmittedToAssessingTransitionReturnsStatusAdvancedVariant() {
    UpdateLoanApplicationStatusService service =
        new UpdateLoanApplicationStatusService(
            id -> Optional.of(applicationWithStatus(ASSESSING)), app -> {});

    UpdateStatusResult result = service.updateStatus(APPLICATION_ID, PENDING_APPROVAL, null);

    assertThat(result).isInstanceOf(UpdateStatusResult.StatusAdvanced.class);
    assertThat(result.application().getStatus()).isEqualTo(PENDING_APPROVAL);
  }

  @Test
  @DisplayName(
      "The one where the domain rejects an invalid transition"
          + " — InvalidStateTransitionException propagates from the service")
  void invalidTransitionExceptionPropagatesFromService() {
    UpdateLoanApplicationStatusService service =
        new UpdateLoanApplicationStatusService(
            id -> Optional.of(applicationWithStatus(LoanApplicationStatus.APPROVED)), app -> {});

    assertThatThrownBy(() -> service.updateStatus(APPLICATION_ID, ASSESSING, null))
        .isInstanceOf(InvalidStateTransitionException.class);
  }

  private static LoanApplication applicationWithStatus(LoanApplicationStatus status) {
    return LoanApplication.reconstitute(
        APPLICATION_ID,
        "APP-2026-A3F1C8",
        "Jane Doe",
        "jane@example.com",
        null,
        LocalDate.of(1985, 3, 15),
        "***-**-6789",
        "123-45-6789",
        "borrower-id",
        UUID.randomUUID(),
        new BigDecimal("350000.00"),
        null,
        null,
        status,
        LocalDateTime.now(ZoneOffset.UTC));
  }
}
