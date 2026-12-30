package com.ai.loan.origination.system.property.config;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides a no-op {@link VectorStore} fallback when no other implementation is registered.
 * Production deployments supply the real bean via Spring AI pgvector auto-configuration.
 */
@Configuration
class VectorConfig {

  /**
   * No-op vector store: add and delete operations are silent; search always returns an empty list.
   * Active only when no other {@link VectorStore} bean is present (e.g. in tests that do not
   * configure an embedding model).
   */
  @Bean
  @ConditionalOnMissingBean(VectorStore.class)
  VectorStore noOpVectorStore() {
    return new VectorStore() {
      @Override
      public void add(List<Document> documents) {}

      @Override
      public void delete(List<String> idList) {}

      @Override
      public void delete(Filter.Expression filterExpression) {}

      @Override
      public List<Document> similaritySearch(SearchRequest request) {
        return List.of();
      }
    };
  }
}
