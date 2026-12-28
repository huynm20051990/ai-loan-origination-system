package com.ai.loan.origination.system.assessment.infrastructure.input.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Unit tests for the Keycloak JWT granted authorities converter. */
@DisplayName("KeycloakJwtGrantedAuthoritiesConverter")
class KeycloakJwtGrantedAuthoritiesConverterTest {

  private final KeycloakJwtGrantedAuthoritiesConverter converter =
      new KeycloakJwtGrantedAuthoritiesConverter();

  @Test
  @DisplayName(
      "The one where the JWT has realm roles BANKER and ADMIN"
          + " — converter returns ROLE_BANKER and ROLE_ADMIN")
  void convertsRealmRolesToGrantedAuthorities() {
    Jwt jwt = buildJwt(Map.of("realm_access", Map.of("roles", List.of("BANKER", "ADMIN"))));

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    assertThat(authorities)
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("ROLE_BANKER", "ROLE_ADMIN");
  }

  @Test
  @DisplayName(
      "The one where the JWT has no realm_access claim — converter returns an empty collection")
  void returnsEmptyWhenRealmAccessClaimAbsent() {
    Jwt jwt = buildJwt(Map.of());

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    assertThat(authorities).isEmpty();
  }

  @Test
  @DisplayName(
      "The one where realm_access.roles is not a collection"
          + " — converter returns an empty collection")
  void returnsEmptyWhenRolesIsNotCollection() {
    Jwt jwt = buildJwt(Map.of("realm_access", Map.of("roles", "not-a-list")));

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    assertThat(authorities).isEmpty();
  }

  private static Jwt buildJwt(Map<String, Object> claims) {
    return Jwt.withTokenValue("token")
        .header("alg", "RS256")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(300))
        .claims(c -> c.putAll(claims))
        .build();
  }
}
