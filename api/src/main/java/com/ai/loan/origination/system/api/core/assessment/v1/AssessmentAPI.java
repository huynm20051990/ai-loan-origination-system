package com.ai.loan.origination.system.api.core.assessment.v1;

import com.ai.loan.origination.system.api.core.assessment.dto.AssessmentResponse;
import com.ai.loan.origination.system.api.core.assessment.dto.StartAssessmentRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/** REST contract for the assessment resource (v1). */
@RequestMapping("/api/v1/assessments")
public interface AssessmentAPI {

  /** Start an automated underwriting assessment for a loan application. */
  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  AssessmentResponse startAssessment(@RequestBody @Valid StartAssessmentRequest request);

  /** Retrieve an existing assessment by its unique identifier. */
  @GetMapping("/{assessmentId}")
  @ResponseStatus(HttpStatus.OK)
  AssessmentResponse getAssessment(@PathVariable UUID assessmentId);

  /** Retrieve an assessment by its associated loan application id. */
  @GetMapping("/by-application/{loanApplicationId}")
  @ResponseStatus(HttpStatus.OK)
  AssessmentResponse getAssessmentByApplication(@PathVariable UUID loanApplicationId);
}
