package com.ai.loan.origination.system.property.acceptance;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for acceptance tests — starts a single shared PostgreSQL container for the entire JVM
 * run. Using a static initializer (singleton pattern) rather than {@code @Testcontainers} prevents
 * the JUnit extension from stopping and restarting the container between subclasses, which would
 * invalidate Spring's cached application context and cause connection failures.
 *
 * <p>Each concrete subclass must carry {@code @Import(TestSecurityConfig.class)} directly on the
 * class declaration (not via inheritance) so that JUnit 5 {@code @Nested} inner classes can inherit
 * it through the enclosing-class chain. Spring traverses enclosing classes when resolving test
 * annotations, but does NOT traverse their superclass hierarchy. {@link SecurityAcceptanceIT} does
 * NOT extend this class — it is standalone and exercises real JWT validation.
 */
@SpringBootTest(
    properties =
        "spring.autoconfigure.exclude="
            + "org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiTextEmbeddingAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.image.GoogleGenAiImageAutoConfiguration,"
            + "org.springframework.ai.model.google.genai.autoconfigure.image.GoogleGenAiImageConnectionAutoConfiguration")
@AutoConfigureMockMvc
abstract class PostgresAcceptanceTest {

  static final PostgreSQLContainer<?> POSTGRES;

  static {
    POSTGRES = new PostgreSQLContainer<>("postgres:17").withReuse(true);
    POSTGRES.start();
  }

  @DynamicPropertySource
  static void registerDatasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }
}
