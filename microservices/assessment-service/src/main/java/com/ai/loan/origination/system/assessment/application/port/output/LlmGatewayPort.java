package com.ai.loan.origination.system.assessment.application.port.output;

import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import java.util.List;

/**
 * Output port for requesting an eligibility decision from the LLM underwriter.
 *
 * <p>Implementations are responsible for constructing the structured prompt, calling the LLM, and
 * parsing the response. If the response cannot be parsed, implementations must throw a {@link
 * RuntimeException} so the workflow can halt and leave the application in ASSESSING status.
 */
public interface LlmGatewayPort {

  /**
   * Submits applicant data and lending policies to the LLM and returns the structured eligibility
   * decision.
   *
   * @throws RuntimeException if the LLM response cannot be parsed into a valid decision
   */
  LlmDecision assess(
      CreditReport creditReport,
      EmploymentHistory employmentHistory,
      FinancialData financialData,
      List<String> policies);
}
