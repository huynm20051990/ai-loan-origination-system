const host = window.location.hostname;

export const environment = {
  production: true,
  apiGatewayUrl: `http://${host}:8081`,
  keycloakUrl: `http://${host}:8080`,
  keycloakRealm: 'loan-origination',
  keycloakClientId: 'loan-origination-ui',
};
