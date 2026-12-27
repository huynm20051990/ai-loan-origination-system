package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

/**
 * HTTP adapter that constructs a structured underwriting prompt from applicant data and lending
 * policies, calls the LLM API, and parses the JSON response into an {@link LlmDecision}.
 *
 * <p>The adapter targets an OpenAI-compatible chat completions endpoint. If the LLM response cannot
 * be parsed into a valid decision, a {@link RuntimeException} is thrown so the assessment workflow
 * halts.
 */
public class LlmGatewayAdapter implements LlmGatewayPort {

  private final RestClient llmClient;
  private final String model;
  private final ObjectMapper objectMapper = new ObjectMapper();

  /** Creates the adapter with a pre-configured RestClient pointing at the LLM API base URL. */
  public LlmGatewayAdapter(RestClient llmClient, String model) {
    this.llmClient = llmClient;
    this.model = model;
  }

  @Override
  public LlmDecision assess(
      CreditReport creditReport,
      EmploymentHistory employmentHistory,
      FinancialData financialData,
      List<String> policies) {
    String prompt = buildPrompt(creditReport, employmentHistory, financialData, policies);
    ChatCompletionResponse response =
        Objects.requireNonNull(
            llmClient
                .post()
                .uri("chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChatCompletionRequest(model, List.of(new Message("user", prompt))))
                .retrieve()
                .body(ChatCompletionResponse.class),
            "LLM API returned an empty response body");
    String raw = response.choices().get(0).message().content();
    String content = extractJson(raw);
    LlmDecisionJson decision = objectMapper.readValue(content, LlmDecisionJson.class);
    return new LlmDecision(decision.eligible(), decision.reason());
  }

  /** Strips markdown code fences and returns the first JSON object found in the text. */
  private String extractJson(String text) {
    int start = text.indexOf('{');
    int end = text.lastIndexOf('}');
    if (start == -1 || end == -1 || end < start) {
      return text;
    }
    return text.substring(start, end + 1);
  }

  private String buildPrompt(
      CreditReport creditReport,
      EmploymentHistory employmentHistory,
      FinancialData financialData,
      List<String> policies) {
    String applicantData =
        """
        creditScore: %d
        totalDebt: %s
        openAccounts: %d
        currentEmployer: %s
        yearsEmployed: %d
        annualSalary: %s
        monthlyIncome: %s
        monthlyExpenses: %s
        assets: %s"""
            .formatted(
                creditReport.creditScore(),
                creditReport.totalDebt(),
                creditReport.openAccounts(),
                employmentHistory.currentEmployer(),
                employmentHistory.yearsEmployed(),
                employmentHistory.annualSalary(),
                financialData.monthlyIncome(),
                financialData.monthlyExpenses(),
                financialData.assets());
    String policyList = policies.stream().map(p -> "- " + p).collect(Collectors.joining("\n"));
    return """
        You are an underwriter.
        ---
        Applicant Data:
        %s
        ---
        Policies:
        %s
        ---
        Output JSON only:
        { "eligible": true|false, "reason": "<explanation>" }"""
        .formatted(applicantData, policyList);
  }

  /** OpenAI-compatible chat completion request. */
  record ChatCompletionRequest(String model, List<Message> messages) {}

  /** A single message in the conversation. */
  record Message(String role, String content) {}

  /** OpenAI-compatible chat completion response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record ChatCompletionResponse(List<Choice> choices) {}

  /** A single choice in the chat completion response. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record Choice(Message message) {}

  /** Parsed LLM decision JSON — intermediate before mapping to domain type. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record LlmDecisionJson(boolean eligible, String reason) {}
}
