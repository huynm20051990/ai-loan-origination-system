package com.ai.loan.origination.system.loan.application.infrastructure.input.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusRequest;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusResponse;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsByBorrowerIdUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.UpdateLoanApplicationStatusUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.UpdateStatusResult;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests for LoanApplicationController response mapping. */
@ExtendWith(MockitoExtension.class)
@DisplayName("LoanApplicationController")
class LoanApplicationControllerTest {

  private static final UUID APP_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
  private static final UUID PROPERTY_ID = UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");

  @Mock private SubmitLoanApplicationUseCase submitLoanApplicationUseCase;

  @Mock private GetLoanApplicationUseCase getLoanApplicationUseCase;

  @Mock private GetLoanApplicationsByBorrowerIdUseCase getLoanApplicationsByBorrowerIdUseCase;

  @Mock private UpdateLoanApplicationStatusUseCase updateLoanApplicationStatusUseCase;

  @Mock private GetLoanApplicationsForBankerUseCase getLoanApplicationsForBankerUseCase;

  @Mock private GetLoanApplicationForBankerUseCase getLoanApplicationForBankerUseCase;

  private LoanApplicationController controller() {
    return new LoanApplicationController(
        submitLoanApplicationUseCase,
        getLoanApplicationUseCase,
        getLoanApplicationsByBorrowerIdUseCase,
        updateLoanApplicationStatusUseCase,
        getLoanApplicationsForBankerUseCase,
        getLoanApplicationForBankerUseCase);
  }

  @Nested
  @DisplayName(
      "Must return a consistent response envelope with borrowerProfile populated only for"
          + " SUBMITTED → ASSESSING")
  class BorrowerProfileMapping {

    @Test
    @DisplayName(
        "The one where update to ASSESSING is returned — response includes borrowerProfile with"
            + " raw SSN")
    void assessingStatusResponseIncludesBorrowerProfileWithRawSsn() {
      given(updateLoanApplicationStatusUseCase.updateStatus(any(), any(), any()))
          .willReturn(
              new UpdateStatusResult.SubmittedToAssessing(
                  reconstituted(LoanApplicationStatus.ASSESSING, "123-45-6789")));

      UpdateLoanApplicationStatusResponse response =
          controller()
              .updateLoanApplicationStatus(
                  APP_ID,
                  new UpdateLoanApplicationStatusRequest(ApplicationStatus.ASSESSING, null));

      assertThat(response.borrowerProfile()).isNotNull();
      assertThat(response.borrowerProfile().ssn()).isEqualTo("123-45-6789");
    }

    @Test
    @DisplayName(
        "The one where any other transition is returned (StatusAdvanced)"
            + " — borrowerProfile is null and envelope fields are present")
    void statusAdvancedResponseHasNullBorrowerProfileAndEnvelopeFields() {
      given(updateLoanApplicationStatusUseCase.updateStatus(any(), any(), any()))
          .willReturn(
              new UpdateStatusResult.StatusAdvanced(
                  reconstituted(LoanApplicationStatus.PENDING_APPROVAL, "123-45-6789")));

      UpdateLoanApplicationStatusResponse response =
          controller()
              .updateLoanApplicationStatus(
                  APP_ID,
                  new UpdateLoanApplicationStatusRequest(ApplicationStatus.PENDING_APPROVAL, null));

      assertThat(response.borrowerProfile()).isNull();
      assertThat(response.id()).isEqualTo(APP_ID);
      assertThat(response.status()).isEqualTo(ApplicationStatus.PENDING_APPROVAL);
    }
  }

  private static LoanApplication reconstituted(LoanApplicationStatus status, String rawSsn) {
    return LoanApplication.reconstitute(
        APP_ID,
        "APP-2026-A3F1C8",
        "Jane Doe",
        "jane@example.com",
        "+1-555-123-4567",
        LocalDate.of(1985, 3, 15),
        "***-**-" + rawSsn.substring(rawSsn.length() - 4),
        rawSsn,
        "borrower-id",
        PROPERTY_ID,
        new BigDecimal("350000.00"),
        "Purchase primary residence",
        null,
        status,
        LocalDateTime.now(ZoneOffset.UTC));
  }
}
