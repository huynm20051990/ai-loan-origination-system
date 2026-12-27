package com.ai.loan.origination.system.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.application.service.FindAssessmentByApplicationService;
import com.ai.loan.origination.system.assessment.domain.model.Assessment;
import com.ai.loan.origination.system.assessment.domain.model.AssessmentStatus;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Service-level tests for the Find Assessment By Application use case. */
@ExtendWith(MockitoExtension.class)
@DisplayName("FindAssessmentByApplicationService")
class FindAssessmentByApplicationServiceTest {

  @Mock private AssessmentRepositoryPort assessmentRepository;

  @Test
  @DisplayName(
      "The one where an assessment exists for the loan application — the same assessment is returned")
  void returnsAssessmentForLoanApplicationId() {
    UUID loanApplicationId = UUID.randomUUID();
    Assessment stored =
        new Assessment(
            UUID.randomUUID(),
            loanApplicationId,
            AssessmentStatus.ASSESSING,
            null,
            Instant.now(),
            null,
            null,
            null,
            null,
            null);
    given(assessmentRepository.findByLoanApplicationId(loanApplicationId))
        .willReturn(Optional.of(stored));

    Assessment result =
        new FindAssessmentByApplicationService(assessmentRepository)
            .findByLoanApplicationId(loanApplicationId);

    assertThat(result).isEqualTo(stored);
  }

  @Test
  @DisplayName(
      "The one where no assessment exists for the loan application"
          + " — service throws ResourceNotFoundException")
  void throwsResourceNotFoundWhenNoAssessmentForLoanApplication() {
    UUID loanApplicationId = UUID.randomUUID();
    given(assessmentRepository.findByLoanApplicationId(loanApplicationId))
        .willReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                new FindAssessmentByApplicationService(assessmentRepository)
                    .findByLoanApplicationId(loanApplicationId))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
