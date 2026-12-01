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
- `POST /logout` — local logout plus RP-initiated logout at the IdP (pac4j `centralLogout`)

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
3. Assert: its `redirect_uri` is the absolute callback URL of the app. The framework's request URL (pac4j `WebContext`) decides this, so a wrong scheme, host or port shows up here.

### runCallbackError(serverUrl)
1. `GET /callback?error=access_denied&error_description=user+denied`
2. Assert: non-200 response (302 or 403)

### runRpInitiatedLogout(serverUrl, mockServer)
1. Authenticate via authorization code flow
2. `POST /logout` → redirect to the IdP end_session endpoint
3. `GET /protected` → 302 redirect to IdP (local session cleared too)

## Config
Use `TestConfigs.oidcConfig(mockOAuthServerUrl)`. Client ID: `test-client-id`, secret: `test-client-secret`.

The config completes the relative callback URL from the incoming request (`DefaultUrlResolver(true)`), which trusts the `Host` header. That is fine in tests; in production configure an absolute callback URL.
