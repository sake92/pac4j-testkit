# Spec: pac4j-testkit — New Test Scenarios

**Date:** 2026-06-03
**Status:** Approved, pending implementation

## Overview

Add 18 new scenario methods across 3 new classes and 2 existing classes, plus 4 new `Config` factories, to cover framework-integration concerns beyond simple auth mechanism verification. Goal: double scenario coverage from 18 to 36 methods.

---

## 1. OIDC Scenarios Expansion (modify existing)

### New Config factory: `TestConfigs.oidcLogoutConfig(String mockOAuthServerUrl)`

Same as existing `oidcConfig()` but with OIDC logout handler configured (RP-initiated logout, post-logout redirect URI set to `/`).

### New Constants
- `TestConstants.LOGOUT_CALLBACK_PATH = "/logout/callback"` — post-logout redirect URI path (if applicable)

### `OidcScenarios.runLogout(String serverUrl, MockOAuth2Server mockServer)`
**Tests:** Framework correctly handles OIDC RP-initiated logout.
1. Complete authorization code flow (user authenticated, session established)
2. POST `/logout` → expect `302` redirect to mock IdP's `end_session_endpoint`
3. Verify redirect `Location` header contains `id_token_hint` and `post_logout_redirect_uri` parameters
4. After logout flow completes, GET `/protected` → `302` redirect to `/authorize` (user no longer authenticated)

**Framework responsibilities tested:** logout endpoint wiring, redirect to IdP logout URL, session cleanup after logout.

### `OidcScenarios.runCallbackError(String serverUrl, String error, String description)`
**Tests:** Framework handles OAuth/OIDC callback errors gracefully.
1. GET `/callback?error=access_denied&error_description=user+denied` → expect `403` or `302` to error page
2. GET `/callback?error=invalid_request&error_description=bad+stuff` → expect `403` or `302` to error page
3. Verify never returns `200` (user is NOT authenticated by a failed callback)

**Framework responsibilities tested:** callback error parameter parsing, error page rendering / response code.

---

## 2. Form Scenarios Expansion (modify existing)

### `FormScenarios.runRedirectAfterLoginToRequestedUrl(String serverUrl)`
**Tests:** Framework saves originally-requested URL and redirects there after login.
1. GET `/protected/admin` with no session → expect `302` to `/login` (framework saves `/protected/admin` as requested URL)
2. POST `/login` with valid credentials → expect `302` redirect to `/protected/admin` (NOT `/protected`)
3. Follow redirect, GET `/protected/admin` → `200`

**Framework responsibilities tested:** `SavedRequestHandler` / `DefaultUrlResolver` integration, redirect-after-login URL restoration.

### `FormScenarios.runLogoutWithCustomRedirect(String serverUrl)`
**Tests:** Framework redirects to configurable URL after logout.
1. Login successfully (POST `/login`)
2. POST `/logout` → expect `302` or `303`
3. Verify `Location` header is `/` (or the configured post-logout redirect URL)
4. GET `/protected` → `302` to `/login` (session cleared)

**Framework responsibilities tested:** logout redirect URL configuration, session invalidation.

---

## 3. Client Chaining Scenarios (new class: `ClientChainingScenarios`)

### New Config factory: `TestConfigs.chainedConfig()`

Config with TWO clients on `/protected`: JWT (`HeaderClient` with `Bearer` prefix, `JwtAuthenticator`) AND API Key (`HeaderClient` with `X-Api-Key` header, `SimpleTestTokenAuthenticator`). Chain order: JWT first, API Key second.

### `runJwtSucceeds(String serverUrl)`
GET `/protected` with valid JWT `Authorization: Bearer` header → `200`

### `runApiKeySucceeds(String serverUrl)`
GET `/protected` with valid `X-Api-Key: test-api-key` header, no Bearer token → `200`

### `runNeitherFails(String serverUrl)`
GET `/protected` with no auth headers → `401`

### `runJwtPriorityOverApiKey(String serverUrl)`
GET `/protected` with BOTH valid JWT AND valid API Key → `200`. The authenticated profile should come from the first matching client (JWT). Tests that framework respects client declaration order.

### `runJwtValidApiKeyInvalid(String serverUrl)`
GET `/protected` with valid JWT + invalid API Key → `200` (first client matches, second ignored).

### `runJwtExpiredApiKeyValid(String serverUrl)`
GET `/protected` with expired JWT + valid API Key → `200` (first client fails, second succeeds — fallback).

**Framework responsibilities tested:** multi-client configuration, client chain ordering, fallback behavior, correct client-matched profile selection.

---

## 4. Session Scenarios (new class: `SessionScenarios`)

**Uses form-based login** but tests session management as a cross-cutting concern. All methods take `serverUrl`.

### `runSessionInvalidation(String serverUrl)`
1. Login via POST `/login` with `testuser`/`testpass` → session created
2. GET `/protected` with session cookies → `200`
3. POST `/logout` → `302`/`303`
4. GET `/protected` with same (now-invalidated) session cookies → `302` to `/login` or `401`

### `runSessionIsolation(String serverUrl)`
1. Create two separate `TestHttpClient` instances (separate cookie jars)
2. Login as `testuser` with client1 → can access `/protected`
3. Login as `admin` with client2 → can access `/protected/admin`
4. Logout client1 only → client1 can no longer access `/protected`
5. Client2 still can access `/protected/admin` → `200`

**Framework responsibilities tested:** session store isolation, cookie scoping, per-session invalidation (not global logout).

---

## 5. Authorizer Scenarios (new class: `AuthorizerScenarios`)

### New Config factories

- `TestConfigs.allRolesAuthorizerConfig()` — JWT config where `/protected` requires `RequireAllRolesAuthorizer("ROLE_USER", "ROLE_ADMIN")` (user must have BOTH roles)
- `TestConfigs.methodMatcherConfig()` — JWT config where `/protected` allows GET but denies POST (uses `HttpMethodMatcher`)
- `TestConfigs.pathMatcherConfig()` — JWT config where `/protected` requires auth but `/other` path is public (uses `PathMatcher`)

### `runRequireAllRolesAccessGranted(String serverUrl)`
GET `/protected` with JWT containing both `ROLE_USER` AND `ROLE_ADMIN` → `200`

### `runRequireAllRolesAccessDenied(String serverUrl)`
GET `/protected` with JWT containing only `ROLE_USER` → `403`

### `runMethodMatcherGetAllowed(String serverUrl)`
GET `/protected` with valid JWT → `200`

### `runMethodMatcherPostDenied(String serverUrl)`
POST `/protected` with valid JWT → `403` (HTTP method not allowed by matcher)

### `runPathMatcherProtected(String serverUrl)`
GET `/protected` with valid JWT → `200`

### `runPathMatcherOtherPublic(String serverUrl)`
GET `/other` with no auth → `200` (path excluded from security matcher)

**Framework responsibilities tested:** authorizer wiring, matcher-based security rules, HTTP method enforcement, path exclusion.

---

## Summary

| Class | Status | New Methods | New Configs | New Constants |
|---|---|---|---|---|
| `OidcScenarios` | Modified | `runLogout`, `runCallbackError` | `oidcLogoutConfig()` | `LOGOUT_CALLBACK_PATH` |
| `FormScenarios` | Modified | `runRedirectAfterLoginToRequestedUrl`, `runLogoutWithCustomRedirect` | — | `POST_LOGOUT_REDIRECT_URL` |
| `ClientChainingScenarios` | New | 6 methods | `chainedConfig()` | — |
| `SessionScenarios` | New | `runSessionInvalidation`, `runSessionIsolation` | — | — |
| `AuthorizerScenarios` | New | 6 methods | `allRolesAuthorizerConfig()`, `methodMatcherConfig()`, `pathMatcherConfig()` | — |
| **Total** | | **18** | **4** | **2** |

**Public API surface after:** 8 → 11 public classes

**Test coverage after:** 18 → 36 scenario methods (+ 18 example tests to be added to `undertow-example-test`)
