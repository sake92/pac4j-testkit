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
        Check.profile(resp, API_KEY_PROFILE_ID, "GET /protected valid API key");
    }

    public static void runMissingKey(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 401, "GET /protected no API key header: expected 401, got " + resp);
    }
}
