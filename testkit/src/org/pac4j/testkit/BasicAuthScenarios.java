package org.pac4j.testkit;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

public final class BasicAuthScenarios {
    private BasicAuthScenarios() {}

    public static void runHappyPath(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var authHeader = basicAuthHeader(USERNAME, PASSWORD);
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of("Authorization", authHeader));
        Check.that(resp.statusCode() == 200, "GET /protected valid basic auth: expected 200, got " + resp);
    }

    public static void runBadCredentials(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var authHeader = basicAuthHeader(USERNAME, "wrongpass");
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of("Authorization", authHeader));
        Check.that(resp.statusCode() == 401, "GET /protected bad basic auth: expected 401, got " + resp);
        checkChallenge(resp);
    }

    public static void runMissingAuth(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 401, "GET /protected no basic auth header: expected 401, got " + resp);
        checkChallenge(resp);
    }

    /** RFC 7235: a 401 must carry a challenge telling the client how to authenticate. */
    private static void checkChallenge(HttpResponse resp) {
        var challenge = resp.headers().get("WWW-Authenticate");
        Check.that(challenge != null && challenge.regionMatches(true, 0, "Basic", 0, 5),
                "401 must include a WWW-Authenticate: Basic challenge, got: " + challenge);
    }

    private static String basicAuthHeader(String username, String password) {
        var encoded = Base64.getEncoder().encodeToString((username + ":" + password).getBytes());
        return "Basic " + encoded;
    }
}
