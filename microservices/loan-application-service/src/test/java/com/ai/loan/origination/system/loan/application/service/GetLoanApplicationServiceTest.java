package com.ai.loan.origination.system.loan.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ai.loan.origination.system.loan.application.application.service.GetLoanApplicationService;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for GetLoanApplicationService business rules. */
@DisplayName("GetLoanApplicationService")
class GetLoanApplicationServiceTest {

  private static final UUID APPLICATION_ID =
      UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
  private static final UUID PROPERTY_ID = UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");
  private static final String BORROWER_ID = "borrower-a-uuid";

  private LoanApplication storedApplication(String borrowerId) {
    return LoanApplication.reconstitute(
        APPLICATION_ID,
        "APP-2026-A3F1C8",
        "Jane Doe",
        "jane@example.com",
        "+1-555-234-5678",
        LocalDate.of(1985, 3, 15),
        "***-**-6789",
        "***-**-6789",
        borrowerId,
        PROPERTY_ID,
        new BigDecimal("350000.00"),
        "Purchase primary residence",
        null,
        LoanApplicationStatus.SUBMITTED,
        LocalDateTime.of(2026, 12, 21, 10, 30, 0));
  }

  @Test
  @DisplayName(
      "The one where application exists — returns full detail with SSN already masked from"
          + " persistence")
  void returnsFullDetailForExistingApplication() {
    GetLoanApplicationService service =
        new GetLoanApplicationService(id -> Optional.of(storedApplication(BORROWER_ID)));

    LoanApplication response = service.get(APPLICATION_ID, BORROWER_ID);

    assertThat(response.getId()).isEqualTo(APPLICATION_ID);
    assertThat(response.getApplicationNumber()).isEqualTo("APP-2026-A3F1C8");
    assertThat(response.getFullName()).isEqualTo("Jane Doe");
    assertThat(response.getEmail()).isEqualTo("jane@example.com");
    assertThat(response.getPhone()).isEqualTo("+1-555-234-5678");
    assertThat(response.getMaskedSsn()).isEqualTo("***-**-6789");
    assertThat(response.getPropertyId()).isEqualTo(PROPERTY_ID);
    assertThat(response.getLoanAmount()).isEqualByComparingTo("350000.00");
    assertThat(response.getLoanPurpose()).isEqualTo("Purchase primary residence");
    assertThat(response.getStatus()).isEqualTo(LoanApplicationStatus.SUBMITTED);
    assertThat(response.getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName(
      "The one where application exists but belongs to a different borrower — throws"
          + " ForbiddenException")
  void throwsForbiddenWhenBorrowerDoesNotOwnApplication() {
    GetLoanApplicationService service =
        new GetLoanApplicationService(id -> Optional.of(storedApplication("borrower-b-uuid")));

    assertThatThrownBy(() -> service.get(APPLICATION_ID, BORROWER_ID))
        .isInstanceOf(ForbiddenException.class);
  }
}
