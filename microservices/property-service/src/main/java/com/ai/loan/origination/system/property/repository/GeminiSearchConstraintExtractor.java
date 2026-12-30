package com.ai.loan.origination.system.property.repository;

import com.ai.loan.origination.system.property.model.SearchConstraints;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Objects;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Extracts structured search constraints from a natural language query using Gemini. Active only
 * when a {@link ChatModel} bean is present in the application context.
 */
@Component
@ConditionalOnBean(ChatModel.class)
public class GeminiSearchConstraintExtractor implements SearchConstraintExtractor {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final ChatModel chatModel;
  private final PromptTemplate promptTemplate;

  public GeminiSearchConstraintExtractor(
      ChatModel chatModel,
      @Value("file:agentic/prompts/search-constraint-extractor.st") Resource promptResource) {
    this.chatModel = chatModel;
    this.promptTemplate = new PromptTemplate(promptResource);
  }

  @Override
  public SearchConstraints extractConstraints(String query) {
    Prompt prompt = promptTemplate.create(Map.of("query", query));
    Generation result = chatModel.call(prompt).getResult();
    if (result == null) {
      return SearchConstraints.noFilter(query);
    }
    String responseText = Objects.requireNonNullElse(result.getOutput().getText(), "");
    return parse(responseText, query);
  }

  private static SearchConstraints parse(String json, String originalQuery) {
    try {
      String trimmed = json.strip();
      int start = trimmed.indexOf('{');
      int end = trimmed.lastIndexOf('}');
      if (start < 0 || end < 0) {
        return SearchConstraints.noFilter(originalQuery);
      }
      JsonNode node = MAPPER.readTree(trimmed.substring(start, end + 1));

      String filterString =
          node.hasNonNull("filterString") ? node.get("filterString").asText() : "";
      String semanticText =
          node.hasNonNull("semanticText") ? node.get("semanticText").asText() : "";

      return new SearchConstraints(
          filterString, semanticText.isBlank() ? originalQuery : semanticText);
    } catch (Exception ignored) {
      return SearchConstraints.noFilter(originalQuery);
    }
  }
}
