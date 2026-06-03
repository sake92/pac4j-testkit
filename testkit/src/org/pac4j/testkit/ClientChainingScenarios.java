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
