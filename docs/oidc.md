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
- `POST /logout` — session invalidation

## Scenarios

### runAuthorizationCodeFlow(serverUrl, mockServer)
1. `GET /protected` -> follow redirects through full OAuth flow
2. Assert: 200

### runLogout(serverUrl, mockServer)
1. Authenticate via authorization code flow
2. `POST /logout` → 302/303 redirect
3. `GET /protected` → 302 redirect to IdP (session invalidated)

### runUnauthenticatedRedirect(serverUrl, mockOAuthServerUrl)
1. `GET /protected` with no session
2. Assert: 302 redirect to IdP authorize endpoint

### runCallbackError(serverUrl)
1. `GET /callback?error=access_denied&error_description=user+denied`
2. Assert: non-200 response (302 or 403)

## Config
Use `TestConfigs.oidcConfig(mockOAuthServerUrl)`. Client ID: `test-client-id`, secret: `test-client-secret`.
