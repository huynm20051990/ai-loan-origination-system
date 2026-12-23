package com.ai.loan.origination.system.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.ai.loan.origination.system.assessment.application.port.output.AssessmentRepositoryPort;
import com.ai.loan.origination.system.assessment.application.service.GetAssessmentService;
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

/** Service-level tests for the Get Assessment use case. */
@ExtendWith(MockitoExtension.class)
@DisplayName("GetAssessmentService")
class GetAssessmentServiceTest {

  @Mock private AssessmentRepositoryPort assessmentRepository;

  @Test
  @DisplayName(
      "The one where an assessment exists in the repository — the same assessment is returned")
  void returnsAssessmentFromRepository() {
    UUID assessmentId = UUID.randomUUID();
    Assessment stored =
        new Assessment(
            assessmentId,
            UUID.randomUUID(),
            AssessmentStatus.ASSESSING,
            null,
            Instant.now(),
            null,
            null,
            null,
            null,
            null);
    given(assessmentRepository.findById(assessmentId)).willReturn(Optional.of(stored));

    Assessment result = new GetAssessmentService(assessmentRepository).getAssessment(assessmentId);

    assertThat(result).isEqualTo(stored);
  }

  @Test
  @DisplayName(
      "The one where the assessment does not exist — service throws ResourceNotFoundException")
  void throwsResourceNotFoundWhenAssessmentDoesNotExist() {
    UUID assessmentId = UUID.randomUUID();
    given(assessmentRepository.findById(assessmentId)).willReturn(Optional.empty());

    assertThatThrownBy(
            () -> new GetAssessmentService(assessmentRepository).getAssessment(assessmentId))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
