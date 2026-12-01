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
        Check.profile(client1.get(serverUrl + PROTECTED_PATH, Map.of()), USERNAME, "client1 access after login");
        Check.profile(client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of()), ADMIN_USERNAME, "client2 admin access after login");

        // logout client1 only
        var logout1 = client1.post(serverUrl + LOGOUT_PATH, Map.of());
        Check.that(Check.isRedirect(logout1), "client1 logout: expected redirect, got " + logout1);

        // client1 can no longer access
        var afterLogout1 = client1.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(afterLogout1.statusCode() == 302, "client1 after logout: expected 302 redirect, got " + afterLogout1.statusCode());

        // client2 still can access (session isolation)
        var client2Protected = client2.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
        Check.profile(client2Protected, ADMIN_USERNAME, "client2 after client1 logout (session isolation)");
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
        // without a pre-login session cookie there is nothing to fixate and the check below would pass vacuously
        Check.that(!preLogin.setCookies().isEmpty(),
                "GET /protected before login set no cookie: expected a session cookie (pac4j saves the requested URL in the session)");
        var attacker = victim.withCopiedCookies();

        var login = victim.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(login), "POST /login: expected redirect, got " + login);
        var victimResp = victim.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.profile(victimResp, USERNAME, "victim after login");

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

    /**
     * Two logged-in users and an anonymous client hit /protected simultaneously:
     * each must see exactly its own profile (or none). Catches session/profile state
     * leaking between concurrent requests.
     */
    public static void runConcurrentSessionsSeeOwnProfile(String serverUrl) throws IOException {
        var user = new TestHttpClient();
        var admin = new TestHttpClient();
        var anonymous = new TestHttpClient();
        var loginUser = user.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(loginUser), "user login: expected redirect, got " + loginUser);
        var loginAdmin = admin.post(serverUrl + LOGIN_PATH, Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD));
        Check.that(Check.isRedirect(loginAdmin), "admin login: expected redirect, got " + loginAdmin);

        Concurrent.run(Concurrent.REQUESTS, i -> {
            switch (i % 3) {
                case 0 -> Check.profile(user.get(serverUrl + PROTECTED_PATH, Map.of()),
                        USERNAME, "concurrent request #" + i + " (user session)");
                case 1 -> Check.profile(admin.get(serverUrl + PROTECTED_PATH, Map.of()),
                        ADMIN_USERNAME, "concurrent request #" + i + " (admin session)");
                default -> {
                    var resp = anonymous.get(serverUrl + PROTECTED_PATH, Map.of());
                    Check.that(resp.statusCode() == 302,
                            "concurrent request #" + i + " (no session): expected 302 redirect to login, got " + resp);
                }
            }
        });
    }
}