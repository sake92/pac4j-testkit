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
- `GET /protected` — requires authenticated OIDC session; body = profile id
- `POST /logout` — local logout plus RP-initiated logout at the IdP (pac4j `centralLogout`)

## Scenarios

### runAuthorizationCodeFlow(serverUrl, mockServer)
1. `GET /protected` -> follow redirects through full OAuth flow
2. Assert: 200, body `testuser`

### runUnauthenticatedRedirect(serverUrl, mockOAuthServerUrl)
1. `GET /protected` with no session
2. Assert: 302 redirect to IdP authorize endpoint
3. Assert: its `redirect_uri` is the absolute callback URL of the app. The framework's request URL (pac4j `WebContext`) decides this, so a wrong scheme, host or port shows up here.

### runAuthorizationCodeFlowKeepsQueryString(serverUrl, mockServer)
1. `GET /protected?tab=keys&tag=a&tag=b%20c` → follow redirects through the full flow
2. Assert: 200, body `testuser`, and the flow ends on the originally requested URL with the query string unchanged

### runRedirectUriBehindProxy(serverUrl, mockOAuthServerUrl)
1. `GET /protected` with `X-Forwarded-Proto: https`, `X-Forwarded-Host: app.example.test`, `X-Forwarded-Port: 443`, as a TLS-terminating reverse proxy would send
2. Assert: redirect to the IdP whose `redirect_uri` starts with `https://app.example.test/callback`

The server under test must trust forwarded headers, as it has to in a deployment behind a proxy (Undertow: `ProxyPeerAddressHandler`; Spring Boot: `server.forward-headers-strategy`). Only trust them when the proxy sets or overwrites them, otherwise clients can spoof the host.

### runCallbackError(serverUrl)
1. `GET /callback?error=access_denied&error_description=user+denied`
2. Assert: non-200 response (302 or 403)
3. `GET /protected` → not 200 (the failed callback left no authenticated session; pac4j may answer 401 because it remembers the failed attempt)

### runRpInitiatedLogout(serverUrl, mockServer)
1. Authenticate via authorization code flow
2. `POST /logout` → redirect to the IdP end_session endpoint
3. `GET /protected` → 302 redirect to IdP (local session cleared too)

## Config
Use `TestConfigs.oidcConfig(mockOAuthServerUrl)`. Client ID: `test-client-id`, secret: `test-client-secret`.

The config completes the relative callback URL from the incoming request (`DefaultUrlResolver(true)`), which trusts the `Host` header. That is fine in tests; in production configure an absolute callback URL.
