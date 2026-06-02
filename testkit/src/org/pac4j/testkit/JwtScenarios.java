package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/** Pre-assembled HTTP test scenarios for JWT (Bearer token) authentication. */
public final class JwtScenarios {

    private JwtScenarios() {}

    /** GET /protected with valid JWT -> 200 */
    public static void runHappyPath(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "GET /protected valid JWT: expected 200, got " + resp;
    }

    /** GET /protected with no token -> 401 */
    public static void runMissingToken(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert resp.statusCode() == 401
                : "GET /protected no token: expected 401, got " + resp;
    }

    /** GET /protected with garbage token -> 401 */
    public static void runInvalidToken(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.invalidToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 401
                : "GET /protected invalid token: expected 401, got " + resp;
    }

    /** GET /protected with expired JWT -> 401 */
    public static void runExpiredToken(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.expiredToken();
        var resp = http.get(serverUrl + PROTECTED_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 401
                : "GET /protected expired token: expected 401, got " + resp;
    }

    /** GET /protected/admin with admin JWT -> 200 */
    public static void runAdminAccess(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validAdminToken();
        var resp = http.get(serverUrl + PROTECTED_ADMIN_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 200
                : "GET /protected/admin admin token: expected 200, got " + resp;
    }

    /** GET /protected/admin with user (non-admin) JWT -> 403 */
    public static void runAdminDenied(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_ADMIN_PATH,
                Map.of("Authorization", "Bearer " + token));
        assert resp.statusCode() == 403
                : "GET /protected/admin user token: expected 403, got " + resp;
    }
}
