# New Test Scenarios Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add 18 new scenario methods (OIDC logout, client chaining, session management, authorizers) and 4 new Config factories to double coverage from 18 to 36.

**Architecture:** Modify 2 existing scenario classes (`OidcScenarios`, `FormScenarios`), create 3 new scenario classes (`ClientChainingScenarios`, `SessionScenarios`, `AuthorizerScenarios`), extend `TestConfigs`/`TestConstants`/`TestTokens`, and add corresponding Undertow example servers and JUnit tests.

**Tech Stack:** Java 21, pac4j 6.1.0, Undertow 2.3.18, OkHttp 5, JUnit 5.12.2, mock-oauth2-server 4.0.0

---

### Task 1: Add new constants and token factory

**Files:**
- Modify: `testkit/src/org/pac4j/testkit/TestConstants.java`
- Modify: `testkit/src/org/pac4j/testkit/TestTokens.java`

- [ ] **Step 1: Add constants to TestConstants.java**

Add two new constants and one new test path:

```java
public static final String UNPROTECTED_PATH = "/other";
public static final String LOGOUT_CALLBACK_PATH = "/logout/callback";
public static final String POST_LOGOUT_REDIRECT_PATH = "/";
```

Full file after edit (showing only the constants section):

```java
package org.pac4j.testkit;

/** Mandated paths, test credentials, and role constants shared by all scenarios and configs. */
public final class TestConstants {

    public static final String PROTECTED_PATH = "/protected";
    public static final String PROTECTED_ADMIN_PATH = "/protected/admin";
    public static final String LOGIN_PATH = "/login";
    public static final String CALLBACK_PATH = "/callback";
    public static final String LOGOUT_PATH = "/logout";
    public static final String UNPROTECTED_PATH = "/other";
    public static final String LOGOUT_CALLBACK_PATH = "/logout/callback";
    public static final String POST_LOGOUT_REDIRECT_PATH = "/";

    public static final String USERNAME = "testuser";
    public static final String PASSWORD = "testpass";
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "adminpass";
    public static final String API_KEY = "test-api-key";

    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private TestConstants() {}
}
```

- [ ] **Step 2: Add dual-role token to TestTokens.java**

Add a `validDualRoleToken()` method that creates a JWT with BOTH `ROLE_USER` and `ROLE_ADMIN` roles:

```java
/** JWT for user "dualuser" with both ROLE_USER and ROLE_ADMIN, valid for 1 hour. */
public static String validDualRoleToken() {
    return createToken("dualuser", List.of(TestConstants.ROLE_USER, TestConstants.ROLE_ADMIN), 3600);
}
```

Add this after line 29 (after `validAdminToken()`). This token is needed by `AuthorizerScenarios.runRequireAllRolesAccessGranted()`.

- [ ] **Step 3: Commit**

```bash
git add testkit/src/org/pac4j/testkit/TestConstants.java testkit/src/org/pac4j/testkit/TestTokens.java
git commit -m "feat: add dual-role JWT token, /other path, logout constants"
```

---

### Task 2: Add new Config factories to TestConfigs

**Files:**
- Modify: `testkit/src/org/pac4j/testkit/TestConfigs.java`

- [ ] **Step 1: Add imports**

Add these imports to the top of `TestConfigs.java`:

```java
import org.pac4j.core.authorization.authorizer.RequireAllRolesAuthorizer;
import org.pac4j.core.matching.matcher.HttpMethodMatcher;
import org.pac4j.core.matching.matcher.PathMatcher;
```

- [ ] **Step 2: Add chainedConfig()**

Add after `basicAuthConfig()` (before `directConfig()`):

```java
/** JWT (Bearer token) AND API Key (X-Api-Key) chained on the same endpoint. JWT tried first. */
public static Config chainedConfig() {
    var signatureConfig = new RSASignatureConfiguration();
    signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
    var jwtClient = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
    jwtClient.setName("JwtClient");
    var apiKeyClient = new HeaderClient("X-Api-Key", new SimpleTestTokenAuthenticator());
    apiKeyClient.setName("ApiKeyClient");
    var clients = new Clients(TestConstants.CALLBACK_PATH, jwtClient, apiKeyClient);
    var config = new Config(clients);
    config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
    return config;
}
```

- [ ] **Step 3: Add oidcLogoutConfig()**

Add after `directConfig()` (before `oidcConfig()`). Currently identical to `oidcConfig()` since OIDC logout behavior is handled by the framework's LogoutHandler (which detects the OIDC profile and redirects to the IdP's `end_session_endpoint` from the discovery document). The config serves as a semantic signal to the framework integrator to wire a LogoutHandler at `/logout`. If specific logout configuration parameters are needed later, they can be added here.

```java
/**
 * OAuth2/OIDC authorization code flow with support for RP-initiated logout.
 * The framework integrator must wire a LogoutHandler at /logout when using this config.
 * @param mockOAuthServerUrl base URL of the running mock-oauth2-server
 */
public static Config oidcLogoutConfig(String mockOAuthServerUrl) {
    return oidcConfig(mockOAuthServerUrl);
}
```

- [ ] **Step 4: Add allRolesAuthorizerConfig()**

Add after `oidcLogoutConfig()` (before `oidcConfig()`):

```java
/** JWT config where /protected requires BOTH ROLE_USER and ROLE_ADMIN. */
public static Config allRolesAuthorizerConfig() {
    var signatureConfig = new RSASignatureConfiguration();
    signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
    var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
    client.setName("HeaderClient");
    var clients = new Clients(TestConstants.CALLBACK_PATH, client);
    var config = new Config(clients);
    config.addAuthorizer("admin", new RequireAllRolesAuthorizer(TestConstants.ROLE_ADMIN));
    config.addAuthorizer("userAndAdmin", new RequireAllRolesAuthorizer(TestConstants.ROLE_USER, TestConstants.ROLE_ADMIN));
    return config;
}
```

- [ ] **Step 5: Add methodMatcherConfig()**

```java
/** JWT config where /protected allows GET but denies POST via HttpMethodMatcher. */
public static Config methodMatcherConfig() {
    var signatureConfig = new RSASignatureConfiguration();
    signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
    var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
    client.setName("HeaderClient");
    var clients = new Clients(TestConstants.CALLBACK_PATH, client);
    var config = new Config(clients);
    config.addMatcher("postDenied", new HttpMethodMatcher(org.pac4j.core.context.HttpConstants.HTTP_METHOD.GET));
    return config;
}
```

- [ ] **Step 6: Add pathMatcherConfig()**

```java
/** JWT config where /protected requires auth but /other is public via PathMatcher. */
public static Config pathMatcherConfig() {
    var signatureConfig = new RSASignatureConfiguration();
    signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
    var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
    client.setName("HeaderClient");
    var clients = new Clients(TestConstants.CALLBACK_PATH, client);
    var config = new Config(clients);
    config.addMatcher("excludedPath", new PathMatcher().excludePath(TestConstants.UNPROTECTED_PATH));
    return config;
}
```

- [ ] **Step 7: Compile and verify**

```bash
deder exec -t compile
```

- [ ] **Step 8: Commit**

```bash
git add testkit/src/org/pac4j/testkit/TestConfigs.java
git commit -m "feat: add chained, oidcLogout, allRolesAuthorizer, methodMatcher, pathMatcher configs"
```

---

### Task 3: OidcScenarios — add runLogout and runCallbackError

**Files:**
- Modify: `testkit/src/org/pac4j/testkit/OidcScenarios.java`

- [ ] **Step 1: Add runLogout method**

Insert after `runAuthorizationCodeFlow()` (before `runUnauthenticatedRedirect()`):

```java
/**
 * RP-initiated logout:
 * 1. Authenticate via OAuth2 flow
 * 2. POST /logout -> framework handles logout (expects redirect)
 * 3. After logout, GET /protected should redirect to authorize (session cleared)
 */
public static void runLogout(String serverUrl, MockOAuth2Server mockServer) throws IOException {
    var http = new TestHttpClient();
    mockServer.enqueueCallback(
            new DefaultOAuth2TokenCallback("default", TestConstants.USERNAME, "test-client-id",
                    List.of("test-client-id"), Map.of("roles", TestConstants.ROLE_USER), 3600L));

    // Step 1: authenticate
    var authResp = http.getFollowRedirects(serverUrl + PROTECTED_PATH, Map.of());
    assert authResp.statusCode() == 200
            : "OIDC logout: auth flow should succeed, got " + authResp;

    // Step 2: POST /logout -> framework must handle logout without crashing
    var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
    assert logoutResp.statusCode() == 302 || logoutResp.statusCode() == 303
            : "POST /logout OIDC: expected redirect, got " + logoutResp;

    // Step 3: after logout, /protected should redirect to authorize (not 200, session cleared)
    var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
    assert afterLogoutResp.statusCode() == 302
            : "GET /protected after OIDC logout: expected 302 redirect to IdP, got " + afterLogoutResp;
}
```

- [ ] **Step 2: Add runCallbackError method**

Add after `runUnauthenticatedRedirect()`:

```java
/**
 * Verify that OAuth callback errors are handled gracefully (not 200).
 * GET /callback?error=access_denied&error_description=user+denied
 */
public static void runCallbackError(String serverUrl) throws IOException {
    var http = new TestHttpClient();
    var resp = http.get(serverUrl + CALLBACK_PATH + "?error=access_denied&error_description=user+denied", Map.of());
    assert resp.statusCode() != 200
            : "OAuth callback error: expected non-200 status, got " + resp;
    assert resp.statusCode() == 302 || resp.statusCode() == 403
            : "OAuth callback error: expected 302 or 403, got " + resp;
}
```

- [ ] **Step 3: Add import**

Add `import static org.pac4j.testkit.TestConstants.LOGOUT_PATH;` (already present via wildcard import `import static org.pac4j.testkit.TestConstants.*;` — verify).

- [ ] **Step 4: Compile**

```bash
deder exec -t compile
```

- [ ] **Step 5: Commit**

```bash
git add testkit/src/org/pac4j/testkit/OidcScenarios.java
git commit -m "feat: add OidcScenarios.runLogout and runCallbackError"
```

---

### Task 4: FormScenarios — add redirect-after-login and custom logout redirect

**Files:**
- Modify: `testkit/src/org/pac4j/testkit/FormScenarios.java`

- [ ] **Step 1: Add runRedirectAfterLoginToRequestedUrl**

Add after `runBadCredentials()` (before `runRedirectWhenUnauthenticated()`):

```java
/**
 * GET /protected/admin without session -> redirect to /login.
 * POST /login -> redirect back to originally requested /protected/admin (not just /protected).
 */
public static void runRedirectAfterLoginToRequestedUrl(String serverUrl) throws IOException {
    var http = new TestHttpClient();
    // Step 1: access protected admin page without auth
    var unauthedResp = http.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
    assert unauthedResp.statusCode() == 302
            : "GET /protected/admin no session: expected 302 redirect to login, got " + unauthedResp;
    var redirectLocation = unauthedResp.headers().get("Location");
    assert redirectLocation != null && redirectLocation.contains(LOGIN_PATH)
            : "GET /protected/admin redirect should go to /login, got: " + redirectLocation;

    // Step 2: login
    var loginResp = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
    assert loginResp.statusCode() == 302
            : "POST /login: expected 302 redirect, got " + loginResp;
    var location = loginResp.headers().get("Location");
    assert location != null && location.contains(PROTECTED_ADMIN_PATH)
            : "POST /login redirect should go to originally requested /protected/admin, got: " + location;

    // Step 3: follow redirect to /protected/admin
    var adminResp = http.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
    assert adminResp.statusCode() == 200
            : "GET /protected/admin after login: expected 200, got " + adminResp;
}
```

- [ ] **Step 2: Add runLogoutWithCustomRedirect**

Add after `runLogout()` (at end of file, before closing brace):

```java
/**
 * POST /logout -> redirects to configured post-logout URL.
 * After logout, /protected is inaccessible.
 */
public static void runLogoutWithCustomRedirect(String serverUrl) throws IOException {
    var http = new TestHttpClient();
    http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
    var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
    assert protectedResp.statusCode() == 200
            : "GET /protected before logout: expected 200, got " + protectedResp;
    var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
    assert logoutResp.statusCode() == 302 || logoutResp.statusCode() == 303
            : "POST /logout: expected redirect, got " + logoutResp;
    var location = logoutResp.headers().get("Location");
    assert location != null && location.equals(POST_LOGOUT_REDIRECT_PATH)
            : "POST /logout redirect should go to configured " + POST_LOGOUT_REDIRECT_PATH + ", got: " + location;
    var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
    assert afterLogoutResp.statusCode() == 302
            : "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp;
}
```

- [ ] **Step 3: Add import for POST_LOGOUT_REDIRECT_PATH**

The static import `import static org.pac4j.testkit.TestConstants.*;` already covers `POST_LOGOUT_REDIRECT_PATH` — verify this compiles.

- [ ] **Step 4: Compile**

```bash
deder exec -t compile
```

- [ ] **Step 5: Commit**

```bash
git add testkit/src/org/pac4j/testkit/FormScenarios.java
git commit -m "feat: add FormScenarios redirect-after-login and custom logout redirect"
```

---

### Task 5: New class — ClientChainingScenarios

**Files:**
- Create: `testkit/src/org/pac4j/testkit/ClientChainingScenarios.java`

- [ ] **Step 1: Create the file**

```java
package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/**
 * Pre-assembled HTTP test scenarios for multiple authentication clients
 * chained on the same protected endpoint. Tests client priority order,
 * fallback, and mixed valid/invalid token handling.
 */
public final class ClientChainingScenarios {

    private ClientChainingScenarios() {}

    /** GET /protected with valid JWT (first in chain) -> 200 */
    public static void runJwtSucceeds(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "chained JWT: expected 200, got " + resp;
    }

    /** GET /protected with valid API key (second in chain) -> 200 */
    public static void runApiKeySucceeds(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("X-Api-Key", API_KEY));
        assert resp.statusCode() == 200
                : "chained API key: expected 200, got " + resp;
    }

    /** GET /protected with no auth headers -> 401 */
    public static void runNeitherFails(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert resp.statusCode() == 401
                : "chained no auth: expected 401, got " + resp;
    }

    /** Both valid JWT and API key -> 200 (JWT has priority) */
    public static void runJwtPriorityOverApiKey(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token, "X-Api-Key", API_KEY));
        assert resp.statusCode() == 200
                : "chained both valid: expected 200 (JWT priority), got " + resp;
    }

    /** Valid JWT + invalid API key -> 200 (first client matches, second ignored) */
    public static void runJwtValidApiKeyInvalid(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token, "X-Api-Key", "wrong-key"));
        assert resp.statusCode() == 200
                : "chained JWT valid, API key invalid: expected 200, got " + resp;
    }

    /** Expired JWT + valid API key -> 200 (first client fails, second succeeds) */
    public static void runJwtExpiredApiKeyValid(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.expiredToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token, "X-Api-Key", API_KEY));
        assert resp.statusCode() == 200
                : "chained JWT expired, API key valid: expected 200 (fallback), got " + resp;
    }
}
```

- [ ] **Step 2: Compile**

```bash
deder exec -t compile
```

- [ ] **Step 3: Commit**

```bash
git add testkit/src/org/pac4j/testkit/ClientChainingScenarios.java
git commit -m "feat: add ClientChainingScenarios (6 methods)"
```

---

### Task 6: New class — SessionScenarios

**Files:**
- Create: `testkit/src/org/pac4j/testkit/SessionScenarios.java`

- [ ] **Step 1: Create the file**

```java
package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/**
 * Pre-assembled HTTP test scenarios for session management.
 * Tests session invalidation (logout) and session isolation
 * (two concurrent users don't interfere).
 */
public final class SessionScenarios {

    private SessionScenarios() {}

    /**
     * Login, access protected resource, logout,
     * verify protected resource is no longer accessible.
     */
    public static void runSessionInvalidation(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        // login
        var loginResp = http.post(serverUrl + LOGIN_PATH,
                Map.of("username", USERNAME, "password", PASSWORD));
        assert loginResp.statusCode() == 302
                : "POST /login: expected 302, got " + loginResp;
        // access protected
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert protectedResp.statusCode() == 200
                : "GET /protected before logout: expected 200, got " + protectedResp;
        // logout
        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        assert logoutResp.statusCode() == 302 || logoutResp.statusCode() == 303
                : "POST /logout: expected redirect, got " + logoutResp;
        // protected inaccessible after logout
        var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert afterLogoutResp.statusCode() == 302
                : "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp;
    }

    /**
     * Two separate users with separate sessions.
     * Logging out user1 does not affect user2's session.
     */
    public static void runSessionIsolation(String serverUrl) throws IOException {
        var client1 = new TestHttpClient();
        var client2 = new TestHttpClient();

        // client1 logs in as testuser
        var login1 = client1.post(serverUrl + LOGIN_PATH,
                Map.of("username", USERNAME, "password", PASSWORD));
        assert login1.statusCode() == 302 : "client1 login: expected 302, got " + login1;

        // client2 logs in as admin
        var login2 = client2.post(serverUrl + LOGIN_PATH,
                Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD));
        assert login2.statusCode() == 302 : "client2 login: expected 302, got " + login2;

        // both can access protected
        assert client1.get(serverUrl + PROTECTED_PATH, Map.of()).statusCode() == 200
                : "client1 access after login: expected 200";
        assert client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of()).statusCode() == 200
                : "client2 admin access after login: expected 200";

        // logout client1 only
        var logout1 = client1.post(serverUrl + LOGOUT_PATH, Map.of());
        assert logout1.statusCode() == 302 || logout1.statusCode() == 303
                : "client1 logout: expected redirect, got " + logout1;

        // client1 can no longer access
        assert client1.get(serverUrl + PROTECTED_PATH, Map.of()).statusCode() == 302
                : "client1 after logout: expected 302 redirect, got " + client1.get(serverUrl + PROTECTED_PATH, Map.of()).statusCode();

        // client2 still can access (session isolation)
        assert client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of()).statusCode() == 200
                : "client2 after client1 logout: expected 200 (session isolation), got " + client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of()).statusCode();
    }
}
```

- [ ] **Step 2: Compile**

```bash
deder exec -t compile
```

- [ ] **Step 3: Commit**

```bash
git add testkit/src/org/pac4j/testkit/SessionScenarios.java
git commit -m "feat: add SessionScenarios (2 methods)"
```

---

### Task 7: New class — AuthorizerScenarios

**Files:**
- Create: `testkit/src/org/pac4j/testkit/AuthorizerScenarios.java`

- [ ] **Step 1: Create the file**

```java
package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/**
 * Pre-assembled HTTP test scenarios for authorization rules:
 * RequireAllRoles authorizer, HTTP method matchers, and path matchers.
 */
public final class AuthorizerScenarios {

    private AuthorizerScenarios() {}

    // --- RequireAllRoles ---

    /** GET /protected with JWT containing both ROLE_USER and ROLE_ADMIN -> 200 */
    public static void runRequireAllRolesAccessGranted(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validDualRoleToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "requireAllRoles both roles: expected 200, got " + resp;
    }

    /** GET /protected with JWT containing only ROLE_USER -> 403 */
    public static void runRequireAllRolesAccessDenied(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 403
                : "requireAllRoles missing role: expected 403, got " + resp;
    }

    // --- Method Matcher ---

    /** GET /protected with valid JWT -> 200 (GET allowed) */
    public static void runMethodMatcherGetAllowed(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "methodMatcher GET: expected 200, got " + resp;
    }

    /** POST /protected with valid JWT -> 403 (POST denied by matcher) */
    public static void runMethodMatcherPostDenied(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.post(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 403
                : "methodMatcher POST: expected 403, got " + resp;
    }

    // --- Path Matcher ---

    /** GET /protected with valid JWT -> 200 (path requires auth) */
    public static void runPathMatcherProtected(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "pathMatcher /protected: expected 200, got " + resp;
    }

    /** GET /other with no auth -> 200 (path excluded from security) */
    public static void runPathMatcherOtherPublic(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + UNPROTECTED_PATH, Map.of());
        assert resp.statusCode() == 200
                : "pathMatcher /other: expected 200 (public), got " + resp;
    }
}
```

Note: `runMethodMatcherPostDenied` passes the Authorization header as a form-encoded POST field. However, the existing `TestHttpClient.post()` sends form params, not authentication. For this test to work, the framework integrator should implement POST `/protected` to accept the `Authorization` header as part of the request (headers from form are not relevant). Actually, looking at `TestHttpClient.post()` — it sends form-encoded body via `FormBody`, but the `Authorization` header would need to be sent differently.

**Correction:** `TestHttpClient.post()` currently only accepts `Map<String, String> formParams`. For the method matcher POST test, we need a POST with `Authorization` header. We'll add a `postWithHeaders` method to `TestHttpClient` or pass headers differently.

Let's handle this in a follow-up task (Task 8).

- [ ] **Step 2: Add postWithHeaders to TestHttpClient**

**Files:**
- Modify: `testkit/src/org/pac4j/testkit/TestHttpClient.java`

Add this method after `postFollowRedirects()`:

```java
HttpResponse post(String url, Map<String, String> headers, Map<String, String> formParams) throws IOException {
    var formBody = new FormBody.Builder();
    formParams.forEach(formBody::add);
    var reqBuilder = new Request.Builder().url(url).post(formBody.build());
    headers.forEach(reqBuilder::addHeader);
    return call(noFollowClient, reqBuilder.build());
}
```

Then update `AuthorizerScenarios.runMethodMatcherPostDenied` to use it:

```java
/** POST /protected with valid JWT -> 403 (POST denied by matcher) */
public static void runMethodMatcherPostDenied(String serverUrl) throws IOException {
    var http = new TestHttpClient();
    var token = TestTokens.validUserToken();
    var resp = http.post(serverUrl + PROTECTED_PATH,
            Map.of("Authorization", "Bearer " + token),
            Map.of());
    assert resp.statusCode() == 403
            : "methodMatcher POST: expected 403, got " + resp;
}
```

- [ ] **Step 3: Compile**

```bash
deder exec -t compile
```

- [ ] **Step 4: Commit**

```bash
git add testkit/src/org/pac4j/testkit/AuthorizerScenarios.java testkit/src/org/pac4j/testkit/TestHttpClient.java
git commit -m "feat: add AuthorizerScenarios (6 methods) + TestHttpClient.post with headers"
```

---

### Task 8: Undertow example — OidcTestServer with logout

**Files:**
- Modify: `examples/undertow/src/org/pac4j/testkit/example/OidcTestServer.java`

- [ ] **Step 1: Add logout endpoint to OidcTestServer**

Add import:
```java
import org.pac4j.undertow.handler.LogoutHandler;
```

Add logout path after the callback path:
```java
pathHandler.addExactPath("/logout", new LogoutHandler(config, "/"));
```

Full file after edit:

```java
package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.CallbackHandler;
import org.pac4j.undertow.handler.LogoutHandler;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class OidcTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public OidcTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var okHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("OK");
        };

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(okHandler, config));
        pathHandler.addExactPath("/callback", CallbackHandler.build(config, null));
        pathHandler.addExactPath("/logout", new LogoutHandler(config, "/"));

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig();
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(sessionHandler)
            .build();
        server.start();
        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }
}
```

- [ ] **Step 2: Compile**

```bash
deder exec -t compile -m undertow-example
```

- [ ] **Step 3: Commit**

```bash
git add examples/undertow/src/org/pac4j/testkit/example/OidcTestServer.java
git commit -m "feat: add /logout endpoint to OidcTestServer"
```

---

### Task 9: Undertow example — new test servers

**Files:**
- Create: `examples/undertow/src/org/pac4j/testkit/example/ChainedTestServer.java`
- Create: `examples/undertow/src/org/pac4j/testkit/example/PathMatcherTestServer.java`
- Create: `examples/undertow/src/org/pac4j/testkit/example/MethodMatcherTestServer.java`

- [ ] **Step 1: Create ChainedTestServer.java**

Follows the same pattern as `JwtTestServer`:

```java
package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class ChainedTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public ChainedTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var okHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("OK");
        };
        var adminOkHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("ADMIN OK");
        };

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(okHandler, config));
        pathHandler.addExactPath("/protected/admin", SecurityHandler.build(adminOkHandler, config, null, "admin"));

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig();
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(sessionHandler)
            .build();
        server.start();
        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }
}
```

- [ ] **Step 2: Create MethodMatcherTestServer.java**

Same as JwtTestServer but with POST support on `/protected`:

```java
package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class MethodMatcherTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public MethodMatcherTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var okHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("OK");
        };

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(okHandler, config, "postDenied"));

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig();
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(sessionHandler)
            .build();
        server.start();
        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }
}
```

- [ ] **Step 3: Create PathMatcherTestServer.java**

Has `/protected` (secured) and `/other` (public):

```java
package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class PathMatcherTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public PathMatcherTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var okHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("OK");
        };

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(okHandler, config));
        pathHandler.addExactPath("/other", okHandler);

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig();
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(sessionHandler)
            .build();
        server.start();
        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }
}
```

- [ ] **Step 4: Compile**

```bash
deder exec -t compile -m undertow-example
```

- [ ] **Step 5: Commit**

```bash
git add examples/undertow/src/org/pac4j/testkit/example/ChainedTestServer.java examples/undertow/src/org/pac4j/testkit/example/MethodMatcherTestServer.java examples/undertow/src/org/pac4j/testkit/example/PathMatcherTestServer.java
git commit -m "feat: add ChainedTestServer, MethodMatcherTestServer, PathMatcherTestServer"
```

---

### Task 10: Undertow example tests — update OidcSelfTest

**Files:**
- Modify: `examples/undertow/test/src/org/pac4j/testkit/example/OidcSelfTest.java`

- [ ] **Step 1: Add logout and callback error tests**

Add new test methods:

```java
@Test void logout() throws Exception {
    OidcScenarios.runLogout(serverUrl, mockServer);
}

@Test void callbackError() throws Exception {
    OidcScenarios.runCallbackError(serverUrl);
}
```

Use `TestConfigs.oidcConfig()` for the base server (login/flow tests) and optionally `TestConfigs.oidcLogoutConfig()` for logout tests:

```java
package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OidcScenarios;
import org.pac4j.testkit.TestConfigs;

class OidcSelfTest {
    private static MockOAuth2Server mockServer;
    private static OidcTestServer undertowServer;
    private static String serverUrl;

    @BeforeAll
    static void startServers() throws Exception {
        mockServer = new MockOAuth2Server();
        mockServer.start();
        String mockServerUrl = mockServer.baseUrl().toString();

        undertowServer = new OidcTestServer(TestConfigs.oidcConfig(mockServerUrl));
        serverUrl = undertowServer.baseUrl();
    }

    @AfterAll
    static void stopServers() {
        undertowServer.close();
        mockServer.shutdown();
    }

    @Test void unauthenticatedRedirect() throws Exception {
        OidcScenarios.runUnauthenticatedRedirect(serverUrl, mockServer.baseUrl().toString());
    }

    @Test void authorizationCodeFlow() throws Exception {
        OidcScenarios.runAuthorizationCodeFlow(serverUrl, mockServer);
    }

    @Test void callbackError() throws Exception {
        OidcScenarios.runCallbackError(serverUrl);
    }
}
```

Note: We need a separate server for logout testing since logout requires the LogoutHandler. Let's add a nested test class or a separate test class `OidcLogoutSelfTest`:

```java
package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OidcScenarios;
import org.pac4j.testkit.TestConfigs;

class OidcLogoutSelfTest {
    private static MockOAuth2Server mockServer;
    private static OidcTestServer undertowServer;
    private static String serverUrl;

    @BeforeAll
    static void startServers() throws Exception {
        mockServer = new MockOAuth2Server();
        mockServer.start();
        String mockServerUrl = mockServer.baseUrl().toString();

        undertowServer = new OidcTestServer(TestConfigs.oidcLogoutConfig(mockServerUrl));
        serverUrl = undertowServer.baseUrl();
    }

    @AfterAll
    static void stopServers() {
        undertowServer.close();
        mockServer.shutdown();
    }

    @Test void logout() throws Exception {
        OidcScenarios.runLogout(serverUrl, mockServer);
    }
}
```

- [ ] **Step 2: Compile**

```bash
deder exec -t compile -m undertow-example-test
```

- [ ] **Step 3: Commit**

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/OidcSelfTest.java
git commit -m "test: add OIDC callback error test + OidcLogoutSelfTest"
```

Wait — we need to create the `OidcLogoutSelfTest.java` file first:

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/OidcSelfTest.java examples/undertow/test/src/org/pac4j/testkit/example/OidcLogoutSelfTest.java
git commit -m "test: add OIDC callback error test + OidcLogoutSelfTest"
```

- [ ] **Step 1b: Create OidcLogoutSelfTest.java**

```java
package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OidcScenarios;
import org.pac4j.testkit.TestConfigs;

class OidcLogoutSelfTest {
    private static MockOAuth2Server mockServer;
    private static OidcTestServer undertowServer;
    private static String serverUrl;

    @BeforeAll
    static void startServers() throws Exception {
        mockServer = new MockOAuth2Server();
        mockServer.start();
        String mockServerUrl = mockServer.baseUrl().toString();

        undertowServer = new OidcTestServer(TestConfigs.oidcLogoutConfig(mockServerUrl));
        serverUrl = undertowServer.baseUrl();
    }

    @AfterAll
    static void stopServers() {
        undertowServer.close();
        mockServer.shutdown();
    }

    @Test void logout() throws Exception {
        OidcScenarios.runLogout(serverUrl, mockServer);
    }
}
```

---

### Task 11: Undertow example tests — update FormSelfTest

**Files:**
- Modify: `examples/undertow/test/src/org/pac4j/testkit/example/FormSelfTest.java`

- [ ] **Step 1: Read current file first, then add new tests**

Add `redirectAfterLogin` and `logoutCustomRedirect` test methods:

```java
@Test void redirectAfterLogin() throws Exception {
    FormScenarios.runRedirectAfterLoginToRequestedUrl(serverUrl);
}

@Test void logoutCustomRedirect() throws Exception {
    FormScenarios.runLogoutWithCustomRedirect(serverUrl);
}
```

Full file:

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.FormScenarios;
import org.pac4j.testkit.TestConfigs;

class FormSelfTest {
    private static FormTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new FormTestServer(TestConfigs.formConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath()           throws Exception { FormScenarios.runHappyPath(serverUrl); }
    @Test void badCredentials()      throws Exception { FormScenarios.runBadCredentials(serverUrl); }
    @Test void redirectWhenUnauthenticated() throws Exception { FormScenarios.runRedirectWhenUnauthenticated(serverUrl); }
    @Test void logout()              throws Exception { FormScenarios.runLogout(serverUrl); }
    @Test void redirectAfterLogin()  throws Exception { FormScenarios.runRedirectAfterLoginToRequestedUrl(serverUrl); }
    @Test void logoutCustomRedirect() throws Exception { FormScenarios.runLogoutWithCustomRedirect(serverUrl); }
}
```

- [ ] **Step 2: Compile**

```bash
deder exec -t compile -m undertow-example-test
```

- [ ] **Step 3: Commit**

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/FormSelfTest.java
git commit -m "test: add FormSelfTest redirectAfterLogin and logoutCustomRedirect"
```

---

### Task 12: New Undertow test — ClientChainingSelfTest

**Files:**
- Create: `examples/undertow/test/src/org/pac4j/testkit/example/ClientChainingSelfTest.java`

- [ ] **Step 1: Create the test file**

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.ClientChainingScenarios;
import org.pac4j.testkit.TestConfigs;

class ClientChainingSelfTest {
    private static ChainedTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new ChainedTestServer(TestConfigs.chainedConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void jwtSucceeds()     throws Exception { ClientChainingScenarios.runJwtSucceeds(serverUrl); }
    @Test void apiKeySucceeds()  throws Exception { ClientChainingScenarios.runApiKeySucceeds(serverUrl); }
    @Test void neitherFails()    throws Exception { ClientChainingScenarios.runNeitherFails(serverUrl); }
    @Test void jwtPriority()     throws Exception { ClientChainingScenarios.runJwtPriorityOverApiKey(serverUrl); }
    @Test void jwtValidApiKeyInvalid() throws Exception { ClientChainingScenarios.runJwtValidApiKeyInvalid(serverUrl); }
    @Test void jwtExpiredApiKeyValid()  throws Exception { ClientChainingScenarios.runJwtExpiredApiKeyValid(serverUrl); }
}
```

- [ ] **Step 2: Compile and run test**

```bash
deder exec -t compile -m undertow-example-test
deder exec -t test -m undertow-example-test
```

- [ ] **Step 3: Commit**

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/ClientChainingSelfTest.java
git commit -m "test: add ClientChainingSelfTest"
```

---

### Task 13: New Undertow test — SessionSelfTest

**Files:**
- Create: `examples/undertow/test/src/org/pac4j/testkit/example/SessionSelfTest.java`

- [ ] **Step 1: Create the test file**

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.SessionScenarios;
import org.pac4j.testkit.TestConfigs;

class SessionSelfTest {
    private static FormTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new FormTestServer(TestConfigs.formConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void sessionInvalidation() throws Exception {
        SessionScenarios.runSessionInvalidation(serverUrl);
    }

    @Test void sessionIsolation() throws Exception {
        SessionScenarios.runSessionIsolation(serverUrl);
    }
}
```

- [ ] **Step 2: Compile and run test**

```bash
deder exec -t compile -m undertow-example-test
deder exec -t test -m undertow-example-test
```

- [ ] **Step 3: Commit**

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/SessionSelfTest.java
git commit -m "test: add SessionSelfTest"
```

---

### Task 14: New Undertow tests — AllRoles, MethodMatcher, PathMatcher

**Files:**
- Create: `examples/undertow/test/src/org/pac4j/testkit/example/AllRolesSelfTest.java`
- Create: `examples/undertow/test/src/org/pac4j/testkit/example/MethodMatcherSelfTest.java`
- Create: `examples/undertow/test/src/org/pac4j/testkit/example/PathMatcherSelfTest.java`

- [ ] **Step 1: Create AllRolesSelfTest.java**

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class AllRolesSelfTest {
    private static JwtTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new JwtTestServer(TestConfigs.allRolesAuthorizerConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void accessGranted() throws Exception {
        AuthorizerScenarios.runRequireAllRolesAccessGranted(serverUrl);
    }

    @Test void accessDenied() throws Exception {
        AuthorizerScenarios.runRequireAllRolesAccessDenied(serverUrl);
    }
}
```

- [ ] **Step 2: Create MethodMatcherSelfTest.java**

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class MethodMatcherSelfTest {
    private static MethodMatcherTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new MethodMatcherTestServer(TestConfigs.methodMatcherConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void getAllowed() throws Exception {
        AuthorizerScenarios.runMethodMatcherGetAllowed(serverUrl);
    }

    @Test void postDenied() throws Exception {
        AuthorizerScenarios.runMethodMatcherPostDenied(serverUrl);
    }
}
```

- [ ] **Step 3: Create PathMatcherSelfTest.java**

```java
package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class PathMatcherSelfTest {
    private static PathMatcherTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new PathMatcherTestServer(TestConfigs.pathMatcherConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void pathProtected() throws Exception {
        AuthorizerScenarios.runPathMatcherProtected(serverUrl);
    }

    @Test void otherPublic() throws Exception {
        AuthorizerScenarios.runPathMatcherOtherPublic(serverUrl);
    }
}
```

- [ ] **Step 4: Compile and run all new tests**

```bash
deder exec -t compile -m undertow-example-test
deder exec -t test -m undertow-example-test
```

- [ ] **Step 5: Commit**

```bash
git add examples/undertow/test/src/org/pac4j/testkit/example/AllRolesSelfTest.java examples/undertow/test/src/org/pac4j/testkit/example/MethodMatcherSelfTest.java examples/undertow/test/src/org/pac4j/testkit/example/PathMatcherSelfTest.java
git commit -m "test: add AllRolesSelfTest, MethodMatcherSelfTest, PathMatcherSelfTest"
```

---

### Task 15: Run all tests to verify

**Files:** None (verification only)

- [ ] **Step 1: Run full test suite**

```bash
deder exec -t test
```

Expected: all existing 18 tests + new 18 tests = 36 passing.

- [ ] **Step 2: Verify individual new tests**

```bash
deder exec -t test org.pac4j.testkit.example.ClientChainingSelfTest
deder exec -t test org.pac4j.testkit.example.SessionSelfTest
deder exec -t test org.pac4j.testkit.example.AllRolesSelfTest
deder exec -t test org.pac4j.testkit.example.MethodMatcherSelfTest
deder exec -t test org.pac4j.testkit.example.PathMatcherSelfTest
deder exec -t test org.pac4j.testkit.example.OidcLogoutSelfTest
```

Expected: all pass.

---

### Task 16: Final commit and verification

**Files:** None

- [ ] **Step 1: Review git status**

```bash
git status
git log --oneline -20
```

Expected: clean working tree, 10+ commits with clear messages.

- [ ] **Step 2: Final full test run**

```bash
deder exec -t test
```

Expected: 36 tests, all green.
