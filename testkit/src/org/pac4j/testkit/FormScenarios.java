package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/** Pre-assembled HTTP test scenarios for form-based authentication. */
public final class FormScenarios {
    private FormScenarios() {}

    /** POST /login with valid credentials, follow redirect to /protected -> 200 */
    public static void runHappyPath(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var loginResp = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(loginResp), "POST /login valid creds: expected redirect, got " + loginResp);
        var location = loginResp.headers().get("Location");
        Check.that(location != null && location.contains(PROTECTED_PATH), "POST /login redirect should go to /protected, got: " + location);
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(protectedResp.statusCode() == 200, "GET /protected after login: expected 200, got " + protectedResp);
    }

    /** GET /logout must not log out (logout changes state, so it must be POST-only). */
    public static void runLogoutRequiresPost(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var login = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        Check.that(Check.isRedirect(login), "POST /login: expected redirect, got " + login);
        http.get(serverUrl + LOGOUT_PATH, Map.of());
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 200, "GET /logout must not log out: GET /protected afterwards expected 200, got " + resp);
    }

    /** POST /login with wrong password -> redirect to /login?error */
    public static void runBadCredentials(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", "wrongpassword"));
        Check.that(Check.isRedirect(resp), "POST /login bad creds: expected redirect, got " + resp);
        var location = resp.headers().get("Location");
        Check.that(location != null && location.contains(LOGIN_PATH) && location.contains("error"), "POST /login bad creds redirect should go to /login?error, got: " + location);
    }

    /**
     * GET /protected/admin without session -> redirect to /login.
     * POST /login -> redirect back to originally requested /protected/admin (not just /protected).
     */
    public static void runRedirectAfterLoginToRequestedUrl(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var unauthedResp = http.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
        Check.that(unauthedResp.statusCode() == 302, "GET /protected/admin no session: expected 302 redirect to login, got " + unauthedResp);
        var redirectLocation = unauthedResp.headers().get("Location");
        Check.that(redirectLocation != null && redirectLocation.contains(LOGIN_PATH), "GET /protected/admin redirect should go to /login, got: " + redirectLocation);

        var loginResp = http.post(serverUrl + LOGIN_PATH, Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD));
        Check.that(Check.isRedirect(loginResp), "POST /login: expected redirect, got " + loginResp);
        var location = loginResp.headers().get("Location");
        Check.that(location != null && location.contains(PROTECTED_ADMIN_PATH), "POST /login redirect should go to originally requested /protected/admin, got: " + location);

        var adminResp = http.get(serverUrl + PROTECTED_ADMIN_PATH, Map.of());
        Check.that(adminResp.statusCode() == 200, "GET /protected/admin after login: expected 200, got " + adminResp);
    }

    /** GET /protected with no session -> redirect to /login */
    public static void runRedirectWhenUnauthenticated(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 302, "GET /protected no session: expected 302 redirect, got " + resp);
        var location = resp.headers().get("Location");
        Check.that(location != null && location.contains(LOGIN_PATH), "GET /protected redirect should go to /login, got: " + location);
    }

    /** POST /logout invalidates session -> /protected redirects to /login */
    public static void runLogout(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(protectedResp.statusCode() == 200, "GET /protected before logout: expected 200, got " + protectedResp);
        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        Check.that(Check.isRedirect(logoutResp), "POST /logout: expected redirect, got " + logoutResp);
        var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(afterLogoutResp.statusCode() == 302, "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp);
    }

    /**
     * POST /logout -> redirects to configured post-logout URL.
     * After logout, /protected is inaccessible.
     */
    public static void runLogoutWithCustomRedirect(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(protectedResp.statusCode() == 200, "GET /protected before logout: expected 200, got " + protectedResp);
        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        Check.that(Check.isRedirect(logoutResp), "POST /logout: expected redirect, got " + logoutResp);
        var location = logoutResp.headers().get("Location");
        Check.that(location != null && location.equals(POST_LOGOUT_REDIRECT_PATH), "POST /logout redirect should go to configured " + POST_LOGOUT_REDIRECT_PATH + ", got: " + location);
        var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(afterLogoutResp.statusCode() == 302, "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp);
    }
}
