# OAuth2/OIDC Authorization Code Flow Test Scenarios

## Prerequisites

Start `MockOAuth2Server` before tests:

```java
MockOAuth2Server mockServer = new MockOAuth2Server();
mockServer.start();
String mockUrl = mockServer.wellKnownUrl("default").toString()
        .replace("/.well-known/openid-configuration", "");
```

## Required Endpoints
- `GET /callback` — OIDC callback endpoint
- `GET /protected` — requires authenticated OIDC session

## Scenarios

### runAuthorizationCodeFlow(serverUrl, mockOAuthServer)
1. `GET /protected` -> follow redirects through full OAuth flow
2. Assert: 200

### runUnauthenticatedRedirect(serverUrl, mockOAuthServerUrl)
1. `GET /protected` with no session
2. Assert: 302 redirect to IdP authorize endpoint

## Config
Use `TestConfigs.oauthConfig(mockOAuthServerUrl)`. Client ID: `test-client-id`, secret: `test-client-secret`.
