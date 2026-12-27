package com.ai.loan.origination.system.loan.application.infrastructure.input.rest;

import com.ai.loan.origination.system.api.core.common.dto.PageResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.ApplicationStatus;
import com.ai.loan.origination.system.api.core.loan.application.dto.BorrowerProfile;
import com.ai.loan.origination.system.api.core.loan.application.dto.LoanApplicationResponse;
import com.ai.loan.origination.system.api.core.loan.application.dto.SubmitLoanApplicationRequest;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusRequest;
import com.ai.loan.origination.system.api.core.loan.application.dto.UpdateLoanApplicationStatusResponse;
import com.ai.loan.origination.system.api.core.loan.application.v1.LoanApplicationAPI;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsByBorrowerIdUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.PagedResult;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationCommand;
import com.ai.loan.origination.system.loan.application.application.port.input.SubmitLoanApplicationUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.UpdateLoanApplicationStatusUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.UpdateStatusResult;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplicationStatus;
import jakarta.annotation.Nullable;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

/** REST controller for loan application operations. */
@RestController
public class LoanApplicationController implements LoanApplicationAPI {

  private final SubmitLoanApplicationUseCase submitLoanApplicationUseCase;
  private final GetLoanApplicationUseCase getLoanApplicationUseCase;
  private final GetLoanApplicationsByBorrowerIdUseCase getLoanApplicationsByBorrowerIdUseCase;
  private final UpdateLoanApplicationStatusUseCase updateLoanApplicationStatusUseCase;
  private final GetLoanApplicationsForBankerUseCase getLoanApplicationsForBankerUseCase;
  private final GetLoanApplicationForBankerUseCase getLoanApplicationForBankerUseCase;

  /** Creates the controller with its required use cases. */
  public LoanApplicationController(
      SubmitLoanApplicationUseCase submitLoanApplicationUseCase,
      GetLoanApplicationUseCase getLoanApplicationUseCase,
      GetLoanApplicationsByBorrowerIdUseCase getLoanApplicationsByBorrowerIdUseCase,
      UpdateLoanApplicationStatusUseCase updateLoanApplicationStatusUseCase,
      GetLoanApplicationsForBankerUseCase getLoanApplicationsForBankerUseCase,
      GetLoanApplicationForBankerUseCase getLoanApplicationForBankerUseCase) {
    this.submitLoanApplicationUseCase = submitLoanApplicationUseCase;
    this.getLoanApplicationUseCase = getLoanApplicationUseCase;
    this.getLoanApplicationsByBorrowerIdUseCase = getLoanApplicationsByBorrowerIdUseCase;
    this.updateLoanApplicationStatusUseCase = updateLoanApplicationStatusUseCase;
    this.getLoanApplicationsForBankerUseCase = getLoanApplicationsForBankerUseCase;
    this.getLoanApplicationForBankerUseCase = getLoanApplicationForBankerUseCase;
  }

  @Override
  public LoanApplicationResponse submitLoanApplication(SubmitLoanApplicationRequest request) {
    SubmitLoanApplicationCommand command =
        new SubmitLoanApplicationCommand(
            request.fullName(),
            request.email(),
            request.phone(),
            request.dateOfBirth(),
            request.ssn(),
            request.propertyId(),
            request.loanAmount(),
            request.loanPurpose());
    return toResponse(submitLoanApplicationUseCase.submit(command, currentBorrowerId()));
  }

  @Override
  public LoanApplicationResponse getLoanApplication(UUID id) {
    return toResponse(getLoanApplicationUseCase.get(id, currentBorrowerId()));
  }

  @Override
  public List<LoanApplicationResponse> getLoanApplicationsByBorrower() {
    return getLoanApplicationsByBorrowerIdUseCase.getByBorrowerId(currentBorrowerId()).stream()
        .map(this::toResponse)
        .collect(Collectors.toList());
  }

  @Override
  public UpdateLoanApplicationStatusResponse updateLoanApplicationStatus(
      UUID applicationId, UpdateLoanApplicationStatusRequest request) {
    LoanApplicationStatus targetStatus = LoanApplicationStatus.valueOf(request.status().name());
    UpdateStatusResult result =
        updateLoanApplicationStatusUseCase.updateStatus(
            applicationId, targetStatus, request.reason());
    return switch (result) {
      case UpdateStatusResult.SubmittedToAssessing r -> toStatusResponse(r.application(), true);
      case UpdateStatusResult.StatusAdvanced r -> toStatusResponse(r.application(), false);
    };
  }

  @Override
  public PageResponse<LoanApplicationResponse> getLoanApplicationsForBanker(
      @Nullable String status, int page, int size) {
    String statusName = status;
    PagedResult<LoanApplication> result =
        getLoanApplicationsForBankerUseCase.getForBanker(statusName, page, size);
    List<LoanApplicationResponse> content =
        result.content().stream().map(this::toResponse).collect(Collectors.toList());
    return new PageResponse<>(
        content, result.page(), result.size(), result.totalElements(), result.totalPages());
  }

  @Override
  public LoanApplicationResponse getLoanApplicationForBanker(UUID id) {
    return toResponse(getLoanApplicationForBankerUseCase.getForBanker(id));
  }

  private LoanApplicationResponse toResponse(LoanApplication app) {
    return new LoanApplicationResponse(
        app.getId(),
        app.getApplicationNumber(),
        app.getBorrowerId(),
        app.getFullName(),
        app.getEmail(),
        app.getPhone(),
        app.getDateOfBirth(),
        app.getMaskedSsn(),
        app.getPropertyId(),
        app.getLoanAmount().setScale(2, RoundingMode.HALF_UP),
        app.getLoanPurpose(),
        ApplicationStatus.valueOf(app.getStatus().name()),
        app.getCreatedAt());
  }

  private UpdateLoanApplicationStatusResponse toStatusResponse(
      LoanApplication app, boolean includeProfile) {
    BorrowerProfile borrowerProfile =
        includeProfile
            ? new BorrowerProfile(
                app.getFullName(),
                app.getEmail(),
                app.getPhone(),
                app.getDateOfBirth(),
                app.getSsn(),
                app.getPropertyId(),
                app.getLoanAmount().setScale(2, RoundingMode.HALF_UP),
                app.getLoanPurpose())
            : null;
    return new UpdateLoanApplicationStatusResponse(
        app.getId(),
        app.getApplicationNumber(),
        ApplicationStatus.valueOf(app.getStatus().name()),
        app.getReason(),
        app.getCreatedAt(),
        borrowerProfile);
  }

  private String currentBorrowerId() {
    Authentication auth =
        Objects.requireNonNull(
            SecurityContextHolder.getContext().getAuthentication(),
            "No authentication in security context");
    return auth.getName();
  }
}
