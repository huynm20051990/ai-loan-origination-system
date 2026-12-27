package com.ai.loan.origination.system.loan.application.infrastructure.input.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Spring Security configuration — secures all endpoints as a JWT resource server. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  /**
   * Configures the security filter chain: all endpoints require a valid JWT except the actuator
   * health endpoint. Sessions are stateless; CSRF is disabled (JWT auth needs neither). Borrowers
   * (role BORROWER) are forbidden from updating application status.
   */
  @Bean
  @ConditionalOnMissingBean(name = "securityFilterChain")
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/actuator/health/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/loan-applications/banker/**")
                    .hasRole("BANKER")
                    .requestMatchers(HttpMethod.PATCH, "/api/v1/loan-applications/*/status")
                    .hasRole("BANKER")
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(AbstractHttpConfigurer::disable)
        .build();
  }

  /**
   * Extracts realm roles from the Keycloak JWT claim {@code realm_access.roles} and maps them to
   * Spring Security {@code GrantedAuthority} objects with a {@code ROLE_} prefix.
   */
  private JwtAuthenticationConverter keycloakJwtConverter() {
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(
        jwt -> {
          Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
          if (realmAccess == null) {
            return List.of();
          }
          if (!(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
          }
          return roles.stream()
              .filter(String.class::isInstance)
              .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
              .collect(Collectors.toList());
        });
    return converter;
  }
}
