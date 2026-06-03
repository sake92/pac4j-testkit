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
                Map.of("Authorization", "Bearer " + token),
                Map.of());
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
