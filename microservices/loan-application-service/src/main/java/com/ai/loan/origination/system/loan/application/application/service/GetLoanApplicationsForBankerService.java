package com.ai.loan.origination.system.loan.application.application.service;

import com.ai.loan.origination.system.loan.application.application.port.input.GetLoanApplicationsForBankerUseCase;
import com.ai.loan.origination.system.loan.application.application.port.input.PagedResult;
import com.ai.loan.origination.system.loan.application.application.port.output.FindLoanApplicationsByStatusPort;
import com.ai.loan.origination.system.loan.application.domain.model.LoanApplication;
import jakarta.annotation.Nullable;
import java.util.List;
import org.springframework.stereotype.Service;

/** Application service that retrieves paginated loan applications for banker review. */
@Service
public class GetLoanApplicationsForBankerService implements GetLoanApplicationsForBankerUseCase {

  private final FindLoanApplicationsByStatusPort findLoanApplicationsByStatusPort;

  public GetLoanApplicationsForBankerService(
      FindLoanApplicationsByStatusPort findLoanApplicationsByStatusPort) {
    this.findLoanApplicationsByStatusPort = findLoanApplicationsByStatusPort;
  }

  @Override
  public PagedResult<LoanApplication> getForBanker(@Nullable String status, int page, int size) {
    List<LoanApplication> content =
        findLoanApplicationsByStatusPort.findByStatus(status, page, size);
    long totalElements = findLoanApplicationsByStatusPort.countByStatus(status);
    int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
    return new PagedResult<>(content, page, size, totalElements, totalPages);
  }
}
