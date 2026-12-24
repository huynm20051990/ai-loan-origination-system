package com.ai.loan.origination.system.assessment.acceptance;

import com.ai.loan.origination.system.assessment.application.port.output.LoanApplicationGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationData;
import com.ai.loan.origination.system.assessment.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Stub {@link LoanApplicationGatewayPort} for acceptance tests.
 *
 * <p>Each sentinel UUID maps to a fixed {@link LoanApplicationData} so acceptance tests can
 * exercise every status branch without a real loan-application-service.
 *
 * <p>{@link #recordedTransitions} captures every {@code transitionApplicationStatus} call so tests
 * can assert that the service issued the expected status update.
 */
@TestConfiguration
class TestLoanApplicationGatewayConfig {

  static final UUID SUBMITTED_APP_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
  static final UUID ASSESSING_APP_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
  static final UUID PENDING_APPROVAL_APP_ID =
      UUID.fromString("aaaaaaaa-0000-0000-0000-000000000003");
  static final UUID INELIGIBLE_APP_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000004");
  static final UUID APPROVED_APP_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000005");
  static final UUID DENIED_APP_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000006");

  /** A SUBMITTED application owned by {@link #BORROWER_A_ID}. Used for ownership tests. */
  static final UUID SUBMITTED_APP_OWNED_BY_BORROWER_A =
      UUID.fromString("aaaaaaaa-0000-0000-0000-000000000007");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} whose identity check will fail. Used
   * for identity verification tests.
   */
  static final UUID SUBMITTED_APP_IDENTITY_FAILS =
      UUID.fromString("aaaaaaaa-0000-0000-0000-000000000008");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} where identity passes and all three
   * data sources (credit, employment, financial) are gathered successfully.
   */
  static final UUID SUBMITTED_APP_DATA_GATHERING =
      UUID.fromString("aaaaaaaa-0000-0000-0000-000000000009");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} used to verify that the lending policy
   * store is queried after all third-party data has been gathered.
   */
  static final UUID SUBMITTED_APP_POLICY_LOOKUP =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000a");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} where identity passes, all data is
   * gathered, and the LLM returns an unparseable response — used to verify the workflow halts.
   */
  static final UUID SUBMITTED_APP_LLM_FAILS =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000b");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} where the full workflow completes
   * successfully and the LLM returns an eligible decision.
   */
  static final UUID SUBMITTED_APP_LLM_ELIGIBLE =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000c");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} where the full workflow completes and
   * the LLM returns an ineligible decision with a reason.
   */
  static final UUID SUBMITTED_APP_LLM_INELIGIBLE =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000d");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} used to verify that an SSN contained in
   * the LLM decision reason is not persisted by the assessment service.
   */
  static final UUID SUBMITTED_APP_SSN_LEAK =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000e");

  /**
   * A SUBMITTED application owned by {@link #BORROWER_A_ID} where the Credit Report API will throw
   * a runtime exception — used to verify that the workflow halts and no loan application status
   * transition occurs.
   */
  static final UUID SUBMITTED_APP_CREDIT_REPORT_FAILS =
      UUID.fromString("aaaaaaaa-0000-0000-0000-00000000000f");

  /**
   * The Keycloak subject (user ID) of borrower A, who owns {@link
   * #SUBMITTED_APP_OWNED_BY_BORROWER_A} and all {@code SUBMITTED_APP_*} sentinel UUIDs.
   */
  static final String BORROWER_A_ID = "borrower-a-user-id";

  /**
   * Default JWT subject used in status-check acceptance tests that need a valid caller but do not
   * test ownership.
   */
  static final String DEFAULT_TEST_BORROWER = "default-test-borrower";

  /**
   * Records every {@code transitionApplicationStatus} call: maps {@code loanApplicationId} to the
   * requested {@code newStatus}. Reset this map in {@code @BeforeEach} between tests.
   */
  final Map<UUID, LoanApplicationStatus> recordedTransitions = new ConcurrentHashMap<>();

  private static final Map<UUID, LoanApplicationData> LOAN_APP_BY_ID =
      Map.ofEntries(
          Map.entry(SUBMITTED_APP_ID, app(LoanApplicationStatus.SUBMITTED, DEFAULT_TEST_BORROWER)),
          Map.entry(ASSESSING_APP_ID, app(LoanApplicationStatus.ASSESSING, DEFAULT_TEST_BORROWER)),
          Map.entry(
              PENDING_APPROVAL_APP_ID,
              app(LoanApplicationStatus.PENDING_APPROVAL, DEFAULT_TEST_BORROWER)),
          Map.entry(
              INELIGIBLE_APP_ID, app(LoanApplicationStatus.INELIGIBLE, DEFAULT_TEST_BORROWER)),
          Map.entry(APPROVED_APP_ID, app(LoanApplicationStatus.APPROVED, DEFAULT_TEST_BORROWER)),
          Map.entry(DENIED_APP_ID, app(LoanApplicationStatus.DENIED, DEFAULT_TEST_BORROWER)),
          Map.entry(
              SUBMITTED_APP_OWNED_BY_BORROWER_A,
              app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_IDENTITY_FAILS,
              appIdentityFails(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_DATA_GATHERING, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_POLICY_LOOKUP, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(SUBMITTED_APP_LLM_FAILS, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_LLM_ELIGIBLE, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_LLM_INELIGIBLE, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(SUBMITTED_APP_SSN_LEAK, app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)),
          Map.entry(
              SUBMITTED_APP_CREDIT_REPORT_FAILS,
              app(LoanApplicationStatus.SUBMITTED, BORROWER_A_ID)));

  private static LoanApplicationData app(LoanApplicationStatus status, String borrowerId) {
    return new LoanApplicationData(
        status, borrowerId, "Test Borrower", "1990-01-01", "000-00-0000");
  }

  /**
   * Builds a loan application snapshot with a sentinel SSN that causes the identity check stub to
   * return {@code false}, simulating a failed identity verification.
   */
  static final String IDENTITY_FAIL_SSN = "IDENTITY-FAIL-SENTINEL";

  private static LoanApplicationData appIdentityFails(
      LoanApplicationStatus status, String borrowerId) {
    return new LoanApplicationData(
        status, borrowerId, "Test Borrower", "1990-01-01", IDENTITY_FAIL_SSN);
  }

  @Bean
  LoanApplicationGatewayPort loanApplicationGatewayPort() {
    return new LoanApplicationGatewayPort() {
      @Override
      public LoanApplicationData getLoanApplication(UUID loanApplicationId) {
        LoanApplicationData data = LOAN_APP_BY_ID.get(loanApplicationId);
        if (data == null) {
          throw new IllegalArgumentException("Unknown sentinel UUID: " + loanApplicationId);
        }
        return data;
      }

      @Override
      public void transitionApplicationStatus(
          UUID loanApplicationId, LoanApplicationStatus newStatus, @Nullable String reason) {
        recordedTransitions.put(loanApplicationId, newStatus);
      }
    };
  }
}
