package com.ai.loan.origination.system.property.repository;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * Registers the active {@link SearchConstraintExtractor} bean. When a Google GenAI API key is
 * configured, registers the Gemini-backed extractor; otherwise registers the no-op fallback.
 *
 * <p>Uses {@code @ConditionalOnProperty} (not {@code @ConditionalOnBean}) because property checks
 * are evaluated during bean-definition registration — before auto-configured beans such as {@link
 * ChatModel} are defined — making them reliable regardless of bean-registration order.
 */
@Configuration
class SearchConstraintConfig {

  /**
   * Gemini-powered extractor — active only when {@code spring.ai.google.genai.api-key} is set.
   * Spring resolves the {@link ChatModel} dependency at instantiation time, after all
   * auto-configuration has run.
   */
  @Bean
  @ConditionalOnProperty("spring.ai.google.genai.api-key")
  public SearchConstraintExtractor geminiSearchConstraintExtractor(
      ChatModel chatModel,
      @Value("file:agentic/prompts/search-constraint-extractor.st") Resource promptResource) {
    return new GeminiSearchConstraintExtractor(chatModel, promptResource);
  }

  /**
   * No-op fallback extractor — active when no {@link SearchConstraintExtractor} bean is present, so
   * the service degrades gracefully to unfiltered semantic search.
   */
  @Bean
  @ConditionalOnMissingBean(SearchConstraintExtractor.class)
  public SearchConstraintExtractor noOpSearchConstraintExtractor() {
    return new NoOpSearchConstraintExtractor();
  }
}
