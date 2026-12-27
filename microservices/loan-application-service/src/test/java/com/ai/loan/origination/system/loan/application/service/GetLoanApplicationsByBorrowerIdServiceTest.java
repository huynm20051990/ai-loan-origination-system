package com.ai.loan.origination.system.loan.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ai.loan.origination.system.loan.application.application.service.GetLoanApplicationsByBorrowerIdService;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for GetLoanApplicationsByBorrowerIdService business rules. */
@DisplayName("GetLoanApplicationsByBorrowerIdService")
class GetLoanApplicationsByBorrowerIdServiceTest {

  private static final UUID APPLICATION_ID =
      UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
  private static final UUID PROPERTY_ID = UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");
  private static final String BORROWER_ID = "borrower-a-uuid";

  private LoanApplication storedApplication() {
    return LoanApplication.reconstitute(
        APPLICATION_ID,
        "APP-2026-A3F1C8",
        "Jane Doe",
        "jane@example.com",
        "+1-555-234-5678",
        LocalDate.of(1985, 3, 15),
        "***-**-6789",
        "***-**-6789",
        BORROWER_ID,
        PROPERTY_ID,
        new BigDecimal("350000.00"),
        "Purchase primary residence",
        null,
        LoanApplicationStatus.SUBMITTED,
        LocalDateTime.of(2026, 12, 21, 10, 30, 0));
  }

  @Test
  @DisplayName(
      "The one where borrower has applications — returns all applications for the borrower")
  void returnsAllApplicationsForBorrower() {
    LoanApplication app = storedApplication();
    GetLoanApplicationsByBorrowerIdService service =
        new GetLoanApplicationsByBorrowerIdService(borrowerId -> List.of(app));

    List<LoanApplication> result = service.getByBorrowerId(BORROWER_ID);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getId()).isEqualTo(APPLICATION_ID);
    assertThat(result.get(0).getBorrowerId()).isEqualTo(BORROWER_ID);
  }

  @Test
  @DisplayName("The one where borrower has no applications — returns empty list")
  void returnsEmptyListWhenBorrowerHasNoApplications() {
    GetLoanApplicationsByBorrowerIdService service =
        new GetLoanApplicationsByBorrowerIdService(borrowerId -> List.of());

    List<LoanApplication> result = service.getByBorrowerId(BORROWER_ID);

    assertThat(result).isEmpty();
  }
}
