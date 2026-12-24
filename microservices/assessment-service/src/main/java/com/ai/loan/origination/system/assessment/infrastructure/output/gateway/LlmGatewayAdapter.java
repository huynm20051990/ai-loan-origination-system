package com.ai.loan.origination.system.assessment.infrastructure.output.gateway;

import com.ai.loan.origination.system.assessment.application.port.output.LlmGatewayPort;
import com.ai.loan.origination.system.assessment.domain.model.CreditReport;
import com.ai.loan.origination.system.assessment.domain.model.EmploymentHistory;
import com.ai.loan.origination.system.assessment.domain.model.FinancialData;
import com.ai.loan.origination.system.assessment.domain.model.LlmDecision;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Spring AI adapter that constructs a structured underwriting prompt from applicant data and
 * lending policies, calls the configured LLM via {@link ChatClient}, and parses the JSON response
 * into an {@link LlmDecision}.
 *
 * <p>The prompt template is loaded from {@code prompts/underwriting-prompt.txt} under the
 * configured agentic base path. If the LLM response cannot be parsed into a valid decision, a
 * {@link RuntimeException} is thrown so the assessment workflow halts.
 */
public class LlmGatewayAdapter implements LlmGatewayPort {

  private final ChatClient chatClient;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final String promptTemplate;

  /** Creates the adapter with a pre-configured {@link ChatClient} and the agentic base path. */
  public LlmGatewayAdapter(ChatClient chatClient, String agenticBasePath) {
    this.chatClient = chatClient;
    Path promptPath = Path.of(agenticBasePath, "prompts", "underwriting-prompt.txt");
    try {
      this.promptTemplate = Files.readString(promptPath, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to load underwriting prompt from " + promptPath, e);
    }
  }

  @Override
  public LlmDecision assess(
      CreditReport creditReport,
      EmploymentHistory employmentHistory,
      FinancialData financialData,
      List<String> policies) {
    String prompt = buildPrompt(creditReport, employmentHistory, financialData, policies);
    String raw =
        Objects.requireNonNull(
            chatClient.prompt().user(prompt).call().content(),
            "LLM returned an empty response body");
    String content = stripMarkdownFences(raw);
    LlmDecisionJson decision = objectMapper.readValue(content, LlmDecisionJson.class);
    if (decision.eligible() == null) {
      throw new RuntimeException("LLM response missing required 'eligible' field");
    }
    return new LlmDecision(decision.eligible(), decision.reason());
  }

  private String buildPrompt(
      CreditReport creditReport,
      EmploymentHistory employmentHistory,
      FinancialData financialData,
      List<String> policies) {
    String policyList = policies.stream().map(p -> "- " + p).collect(Collectors.joining("\n"));
    return new PromptTemplate(promptTemplate)
        .render(
            Map.of(
                "creditScore", creditReport.creditScore(),
                "totalDebt", creditReport.totalDebt(),
                "openAccounts", creditReport.openAccounts(),
                "currentEmployer", employmentHistory.currentEmployer(),
                "yearsEmployed", employmentHistory.yearsEmployed(),
                "annualSalary", employmentHistory.annualSalary(),
                "monthlyIncome", financialData.monthlyIncome(),
                "monthlyExpenses", financialData.monthlyExpenses(),
                "assets", financialData.assets(),
                "policies", policyList));
  }

  /** Strips ```json ... ``` or ``` ... ``` markdown fences that some LLMs wrap responses in. */
  private static String stripMarkdownFences(String text) {
    String trimmed = text.strip();
    if (trimmed.startsWith("```")) {
      int firstNewline = trimmed.indexOf('\n');
      int lastFence = trimmed.lastIndexOf("```");
      if (firstNewline != -1 && lastFence > firstNewline) {
        return trimmed.substring(firstNewline + 1, lastFence).strip();
      }
    }
    return trimmed;
  }

  /** Parsed LLM decision JSON — intermediate before mapping to domain type. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record LlmDecisionJson(Boolean eligible, String reason) {}
}
