package com.ai.loan.origination.system.loan.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.loan.application.application.service.SubmitLoanApplicationService;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.util.exception.ConflictException;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for SubmitLoanApplicationService business rules. */
@DisplayName("SubmitLoanApplicationService")
class SubmitLoanApplicationServiceTest {

  private static final UUID EXISTING_PROPERTY =
      UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");
  private static final LocalDate ADULT_DOB = LocalDate.of(1985, 3, 15);

  /** Service wired with: all properties exist, no active applications, no-op save. */
  private final SubmitLoanApplicationService service =
      new SubmitLoanApplicationService(propertyId -> true, (ssn, pid) -> false, app -> {});

  @Test
  @DisplayName(
      "The one where a valid application is submitted — it is saved via the port with status"
          + " SUBMITTED")
  void submittingValidApplicationSavesIt() {
    List<LoanApplication> saved = new ArrayList<>();
    var serviceWithCapture =
        new SubmitLoanApplicationService(propertyId -> true, (ssn, pid) -> false, saved::add);
    var request =
        new SubmitLoanApplicationRequest(
            "Jane Doe",
            "jane@example.com",
            null,
            ADULT_DOB,
            "123-45-6789",
            EXISTING_PROPERTY,
            new BigDecimal("350000.00"),
            null);

    serviceWithCapture.submit(request);

    assertThat(saved).hasSize(1);
    assertThat(saved.get(0).getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
  }

  @Test
  @DisplayName(
      "The one where two applications are submitted — each receives a distinct UUID application"
          + " number")
  void twoApplicationsGetDistinctApplicationNumbers() {
    var request1 =
        new SubmitLoanApplicationRequest(
            "Alice Smith",
            "alice@example.com",
            null,
            ADULT_DOB,
            "111-11-1111",
            EXISTING_PROPERTY,
            new BigDecimal("200000.00"),
            null);
    var request2 =
        new SubmitLoanApplicationRequest(
            "Bob Jones",
            "bob@example.com",
            null,
            ADULT_DOB,
            "222-22-2222",
            EXISTING_PROPERTY,
            new BigDecimal("300000.00"),
            null);

    var r1 = service.submit(request1);
    var r2 = service.submit(request2);

    assertThat(r1.applicationNumber()).isNotEqualTo(r2.applicationNumber());
  }

  @Test
  @DisplayName(
      "The one where borrower is 17 years old on submission date — rejected with"
          + " InvalidInputException on dateOfBirth")
  void rejectsBorrowerUnder18() {
    var request =
        new SubmitLoanApplicationRequest(
            "Jane Doe",
            "jane@example.com",
            null,
            LocalDate.of(2009, 1, 1),
            "123-45-6789",
            EXISTING_PROPERTY,
            new BigDecimal("350000.00"),
            null);

    assertThatThrownBy(() -> service.submit(request))
        .isInstanceOf(InvalidInputException.class)
        .hasMessageContaining("18");
  }

  @Test
  @DisplayName("The one where borrower turns exactly 18 today — accepted with status SUBMITTED")
  void acceptsBorrowerWhoTurns18Today() {
    LocalDate exactly18Today = LocalDate.now(ZoneOffset.UTC).minusYears(18);
    var request =
        new SubmitLoanApplicationRequest(
            "Jane Doe",
            "jane@example.com",
            null,
            exactly18Today,
            "123-45-6789",
            EXISTING_PROPERTY,
            new BigDecimal("350000.00"),
            null);

    var response = service.submit(request);

    assertThat(response.status()).isEqualTo(ApplicationStatus.SUBMITTED);
  }

  @Test
  @DisplayName(
      "The one where propertyId does not match any property — rejected with"
          + " ResourceNotFoundException")
  void rejectsApplicationWhenPropertyDoesNotExist() {
    var serviceWithNoProperties =
        new SubmitLoanApplicationService(propertyId -> false, (ssn, pid) -> false, app -> {});
    var request =
        new SubmitLoanApplicationRequest(
            "Jane Doe",
            "jane@example.com",
            null,
            ADULT_DOB,
            "123-45-6789",
            UUID.randomUUID(),
            new BigDecimal("350000.00"),
            null);

    assertThatThrownBy(() -> serviceWithNoProperties.submit(request))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  @DisplayName(
      "The one where borrower already has an active application for the same property —"
          + " rejected with ConflictException")
  void rejectsDuplicateActiveApplication() {
    var serviceWithActiveApp =
        new SubmitLoanApplicationService(propertyId -> true, (ssn, pid) -> true, app -> {});
    var request =
        new SubmitLoanApplicationRequest(
            "Jane Doe",
            "jane@example.com",
            null,
            ADULT_DOB,
            "123-45-6789",
            EXISTING_PROPERTY,
            new BigDecimal("350000.00"),
            null);

    assertThatThrownBy(() -> serviceWithActiveApp.submit(request))
        .isInstanceOf(ConflictException.class);
  }
}
