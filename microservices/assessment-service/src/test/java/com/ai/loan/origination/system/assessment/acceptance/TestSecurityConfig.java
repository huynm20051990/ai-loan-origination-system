package com.ai.loan.origination.system.assessment.acceptance;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Test-only security configuration that permits all requests, allowing acceptance tests to focus on
 * the HTTP contract rather than auth infrastructure.
 *
 * <p>The bean is named {@code securityFilterChain} to override (replace) the production bean of the
 * same name. {@code spring.main.allow-bean-definition-overriding=true} in {@code
 * src/test/resources/application.properties} enables this replacement.
 */
@TestConfiguration
class TestSecurityConfig {

  /** Overrides the production security filter chain, permitting all requests without auth. */
  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
        .csrf(AbstractHttpConfigurer::disable)
        .build();
  }
}
