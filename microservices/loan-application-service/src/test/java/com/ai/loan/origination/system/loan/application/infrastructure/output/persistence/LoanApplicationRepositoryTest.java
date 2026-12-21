package com.ai.loan.origination.system.loan.application.infrastructure.output.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.loan.application.application.port.output.ActiveApplicationCheckPort;
import com.ai.loan.origination.system.loan.application.application.port.output.SaveLoanApplicationPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Repository tests for loan application persistence. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(LoanApplicationJpaAdapter.class)
@DisplayName("Loan application repository")
class LoanApplicationRepositoryTest {

  private static final UUID PROPERTY_ID = UUID.fromString("d290f1ee-6c54-4b01-90e6-d701748f0851");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17").withReuse(true);

  @Autowired private LoanApplicationJpaRepository repository;
  @Autowired private ActiveApplicationCheckPort activeApplicationCheckPort;
  @Autowired private SaveLoanApplicationPort saveLoanApplicationPort;
  @Autowired private TestEntityManager em;

  @Test
  @DisplayName("The one where a submitted application is persisted — it can be retrieved by its id")
  void savedApplicationCanBeRetrievedById() {
    LoanApplicationEntity entity =
        buildLoanApplication(
            UUID.randomUUID(), "123-45-6789", PROPERTY_ID, ApplicationStatus.SUBMITTED);
    em.persist(entity);
    em.flush();

    var found = repository.findById(entity.getId());

    assertThat(found).isPresent();
    assertThat(found.get().getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
  }

  @Test
  @DisplayName(
      "The one where a loan application is saved via the port — it can be retrieved by its id"
          + " with status SUBMITTED and masked SSN")
  void savePortPersistsApplicationToDatabase() {
    LoanApplication application =
        new LoanApplication(
            "test-borrower-id",
            "Jane Doe",
            "jane@example.com",
            null,
            LocalDate.of(1985, 3, 15),
            "123-45-6789",
            PROPERTY_ID,
            new BigDecimal("350000.00"),
            null);

    saveLoanApplicationPort.save(application);
    em.flush();
    em.clear();

    var found = repository.findById(application.getId());
    assertThat(found).isPresent();
    assertThat(found.get().getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    assertThat(found.get().getMaskedSsn()).isEqualTo("***-**-6789");
    assertThat(found.get().getBorrowerSsn()).isEqualTo("123-45-6789");
  }

  @ParameterizedTest(name = "The one where status is {0} — hasActiveApplication returns {1}")
  @MethodSource("activeApplicationStatusCases")
  @DisplayName("Active-application check reflects which statuses count as active")
  void activeApplicationCheckReflectsActiveStatuses(
      ApplicationStatus status, boolean expectedResult) {
    em.persist(buildLoanApplication(UUID.randomUUID(), "123-45-6789", PROPERTY_ID, status));
    em.flush();

    assertThat(activeApplicationCheckPort.hasActiveApplication("123-45-6789", PROPERTY_ID))
        .isEqualTo(expectedResult);
  }

  static Stream<Arguments> activeApplicationStatusCases() {
    return Stream.of(
        Arguments.of(ApplicationStatus.SUBMITTED, true),
        Arguments.of(ApplicationStatus.ASSESSING, true),
        Arguments.of(ApplicationStatus.PENDING_APPROVAL, true),
        Arguments.of(ApplicationStatus.INELIGIBLE, false),
        Arguments.of(ApplicationStatus.APPROVED, false),
        Arguments.of(ApplicationStatus.DENIED, false),
        Arguments.of(ApplicationStatus.CLOSED, false));
  }

  private static LoanApplicationEntity buildLoanApplication(
      UUID id, String borrowerSsn, UUID propertyId, ApplicationStatus status) {
    return new LoanApplicationEntity(
        id,
        "APP-2026-A3F1C8",
        "test-borrower-id",
        "Jane Doe",
        "jane@example.com",
        null,
        LocalDate.of(1985, 3, 15),
        "***-**-" + borrowerSsn.substring(borrowerSsn.length() - 4),
        borrowerSsn,
        propertyId,
        new BigDecimal("350000.00"),
        null,
        status,
        LocalDateTime.now(ZoneOffset.UTC));
  }
}
