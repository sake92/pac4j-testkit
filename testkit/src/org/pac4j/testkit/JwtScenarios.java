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
        Check.profile(resp, USERNAME, "GET /protected valid JWT");
    }

    /** GET /protected with no token -> 401 */
    public static void runMissingToken(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 401, "GET /protected no token: expected 401, got " + resp);
    }

    /** GET /protected/admin with admin JWT -> 200 */
    public static void runAdminAccess(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validAdminToken();
        var resp = http.get(serverUrl + PROTECTED_ADMIN_PATH,
                Map.of("Authorization", "Bearer " + token));
        Check.profile(resp, ADMIN_USERNAME, "GET /protected/admin admin token");
    }

    /** GET /protected/admin with user (non-admin) JWT -> 403 */
    public static void runAdminDenied(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var token = TestTokens.validUserToken();
        var resp = http.get(serverUrl + PROTECTED_ADMIN_PATH,
                Map.of("Authorization", "Bearer " + token));
        Check.that(resp.statusCode() == 403, "GET /protected/admin user token: expected 403, got " + resp);
    }

    /**
     * Many simultaneous requests from different users (and anonymous ones) on /protected:
     * each must see exactly its own profile. Catches profile/context state leaking between
     * concurrent requests (thread-locals, shared mutable context, async context propagation).
     */
    public static void runConcurrentRequestsSeeOwnProfile(String serverUrl) throws IOException {
        var userToken = TestTokens.validUserToken();
        var adminToken = TestTokens.validAdminToken();
        var user = new TestHttpClient();
        var admin = new TestHttpClient();
        var anonymous = new TestHttpClient();
        Concurrent.run(Concurrent.REQUESTS, i -> {
            switch (i % 3) {
                case 0 -> Check.profile(user.get(serverUrl + PROTECTED_PATH, Map.of("Authorization", "Bearer " + userToken)),
                        USERNAME, "concurrent request #" + i + " (user JWT)");
                case 1 -> Check.profile(admin.get(serverUrl + PROTECTED_PATH, Map.of("Authorization", "Bearer " + adminToken)),
                        ADMIN_USERNAME, "concurrent request #" + i + " (admin JWT)");
                default -> {
                    var resp = anonymous.get(serverUrl + PROTECTED_PATH, Map.of());
                    Check.that(resp.statusCode() == 401,
                            "concurrent request #" + i + " (no token): expected 401, got " + resp);
                }
            }
        });
    }
}