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
import org.springframework.core.io.Resource;

/**
 * Extracts structured search constraints from a natural language query using Gemini. Registered as
 * a bean only when a {@link ChatModel} bean is present in the application context — see {@link
 * SearchConstraintConfig}.
 */
public class GeminiSearchConstraintExtractor implements SearchConstraintExtractor {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final ChatModel chatModel;
  private final PromptTemplate promptTemplate;

  /** Constructs the extractor with the given chat model and prompt template resource. */
  public GeminiSearchConstraintExtractor(ChatModel chatModel, Resource promptResource) {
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
