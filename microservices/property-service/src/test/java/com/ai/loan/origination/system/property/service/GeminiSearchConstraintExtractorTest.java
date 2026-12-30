package com.ai.loan.origination.system.property.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.ai.loan.origination.system.property.model.SearchConstraints;
import com.ai.loan.origination.system.property.repository.GeminiSearchConstraintExtractor;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

@ExtendWith(MockitoExtension.class)
class GeminiSearchConstraintExtractorTest {

  @Mock ChatModel chatModel;

  /** Loads the actual prompt template from the project root — matches what production uses. */
  private static final Resource PROMPT_RESOURCE =
      new FileSystemResource("agentic/prompts/search-constraint-extractor.st");

  @Test
  @DisplayName(
      "The one where a query mentioning a city extracts a filter expression and semantic text")
  void extractsCityFromQuery() {
    given(chatModel.call(any(Prompt.class)))
        .willReturn(response("{\"filterString\":\"city == 'Denver'\",\"semanticText\":\"condo\"}"));

    GeminiSearchConstraintExtractor extractor =
        new GeminiSearchConstraintExtractor(chatModel, PROMPT_RESOURCE);
    SearchConstraints constraints = extractor.extractConstraints("nice condo in Denver");

    assertThat(constraints.filterExpression()).isEqualTo("city == 'Denver'");
    assertThat(constraints.semanticQuery()).isEqualTo("condo");
  }

  private static ChatResponse response(String text) {
    return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
  }
}
