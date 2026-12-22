package com.ai.loan.origination.system.loan.application.acceptance;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for acceptance tests that need a real PostgreSQL database. Uses the singleton
 * container pattern so the container stays alive across all subclasses, preserving Spring's cached
 * test context.
 *
 * <p>Provides {@link SpringBootTest} with {@link TestPropertyLookupConfig} and {@link
 * TestSecurityConfig} wired in, and {@link AutoConfigureMockMvc} — subclasses only need to
 * {@code @Autowired MockMvcTester}.
 *
 * <p>Do NOT extend this class from tests that need real JWT validation — use a standalone {@link
 * SpringBootTest} instead (see {@link SecurityAcceptanceIT}).
 */
@SpringBootTest(classes = {TestPropertyLookupConfig.class, TestSecurityConfig.class})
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
