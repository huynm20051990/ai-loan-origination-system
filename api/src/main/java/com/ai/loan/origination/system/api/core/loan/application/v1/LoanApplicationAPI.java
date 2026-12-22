package com.ai.loan.origination.system.api.core.loan.application.v1;

import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusRequest;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/** REST contract for the loan application resource (v1). */
@RequestMapping("/api/v1")
public interface LoanApplicationAPI {

  /** Submit a new loan application. */
  @PostMapping("/loan-applications")
  @ResponseStatus(HttpStatus.CREATED)
  LoanApplicationResponse submitLoanApplication(
      @RequestBody @Valid SubmitLoanApplicationRequest request);

  /** Retrieve a loan application by its id. */
  @GetMapping("/loan-applications/{id}")
  @ResponseStatus(HttpStatus.OK)
  LoanApplicationResponse getLoanApplication(@PathVariable UUID id);

  /** Update the status of a loan application. */
  @PatchMapping("/loan-applications/{applicationId}/status")
  @ResponseStatus(HttpStatus.OK)
  UpdateLoanApplicationStatusResponse updateLoanApplicationStatus(
      @PathVariable UUID applicationId,
      @RequestBody @Valid UpdateLoanApplicationStatusRequest request);
}
