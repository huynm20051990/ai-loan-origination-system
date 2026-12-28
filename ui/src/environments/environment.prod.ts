const origin = window.location.origin;

export const environment = {
  production: true,
  apiGatewayUrl: origin,
  keycloakUrl: `${origin}/auth`,
  keycloakRealm: 'loan-origination',
  keycloakClientId: 'loan-origination-ui',
};
