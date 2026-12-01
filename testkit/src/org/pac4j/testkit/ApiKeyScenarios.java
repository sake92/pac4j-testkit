package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/** Pre-assembled HTTP test scenarios for API key (direct client) authentication. */
public final class ApiKeyScenarios {
    private ApiKeyScenarios() {}

    public static void runHappyPath(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of("X-Api-Key", API_KEY));
        Check.that(resp.statusCode() == 200, "GET /protected valid API key: expected 200, got " + resp);
    }

    public static void runBadKey(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of("X-Api-Key", "wrong-key"));
        Check.that(resp.statusCode() == 401, "GET /protected bad API key: expected 401, got " + resp);
    }

    public static void runMissingKey(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 401, "GET /protected no API key header: expected 401, got " + resp);
    }
}
