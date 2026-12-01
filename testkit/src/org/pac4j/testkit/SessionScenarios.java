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
        Check.that(Check.isRedirect(loginResp), "POST /login: expected redirect, got " + loginResp);
        // access protected
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(protectedResp.statusCode() == 200, "GET /protected before logout: expected 200, got " + protectedResp);
        // logout
        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        Check.that(Check.isRedirect(logoutResp), "POST /logout: expected redirect, got " + logoutResp);
        // protected inaccessible after logout
        var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(afterLogoutResp.statusCode() == 302, "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp);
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
        Check.that(Check.isRedirect(login1), "client1 login: expected redirect, got " + login1);

        // client2 logs in as admin
        var login2 = client2.post(serverUrl + LOGIN_PATH,
                Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD));
        Check.that(Check.isRedirect(login2), "client2 login: expected redirect, got " + login2);

        // both can access protected
        Check.that(client1.get(serverUrl + PROTECTED_PATH, Map.of()).statusCode() == 200, "client1 access after login: expected 200");
        Check.that(client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of()).statusCode() == 200, "client2 admin access after login: expected 200");

        // logout client1 only
        var logout1 = client1.post(serverUrl + LOGOUT_PATH, Map.of());
        Check.that(Check.isRedirect(logout1), "client1 logout: expected redirect, got " + logout1);

        // client1 can no longer access
        var afterLogout1 = client1.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(afterLogout1.statusCode() == 302, "client1 after logout: expected 302 redirect, got " + afterLogout1.statusCode());

        // client2 still can access (session isolation)
        var client2Protected = client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
        Check.that(client2Protected.statusCode() == 200, "client2 after client1 logout: expected 200 (session isolation), got " + client2Protected.statusCode());
    }
}
