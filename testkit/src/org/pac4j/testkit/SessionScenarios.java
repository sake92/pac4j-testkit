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

    /**
     * Session fixation: a session identifier issued before login must not become authenticated.
     * 1. Client gets a pre-login session (GET /protected -> redirect to login).
     * 2. An attacker holds a copy of those cookies.
     * 3. Client logs in. The attacker's copy must still be unauthenticated.
     */
    public static void runSessionFixation(String serverUrl) throws IOException {
        var victim = new TestHttpClient();
        var preLogin = victim.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(preLogin.statusCode() == 302, "GET /protected before login: expected 302, got " + preLogin);
        var attacker = victim.withCopiedCookies();

        var login = victim.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(login), "POST /login: expected redirect, got " + login);
        var victimResp = victim.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(victimResp.statusCode() == 200, "victim after login: expected 200, got " + victimResp);

        var attackerResp = attacker.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(attackerResp.statusCode() != 200,
                "session fixation: pre-login cookies became authenticated after login (renew the session on login), got " + attackerResp);
    }

    /**
     * Cookies set by a successful login (the renewed session cookie) must be HttpOnly and carry a SameSite attribute.
     * Secure is not checked: the scenarios run over plain http.
     */
    public static void runSessionCookieFlags(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var login = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(login), "POST /login: expected redirect, got " + login);
        Check.that(!login.setCookies().isEmpty(),
                "POST /login set no cookie: expected a (renewed) session cookie");
        for (var cookie : login.setCookies()) {
            var lower = cookie.toLowerCase(java.util.Locale.ROOT);
            Check.that(lower.contains("httponly"), "login cookie must be HttpOnly: " + cookie);
            Check.that(lower.contains("samesite="), "login cookie must set SameSite: " + cookie);
        }
    }
}
