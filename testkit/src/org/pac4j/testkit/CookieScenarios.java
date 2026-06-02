package org.pac4j.testkit;

import java.io.IOException;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

public final class CookieScenarios {
    private CookieScenarios() {}

    public static void runHappyPath(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var loginResp = http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        assert loginResp.statusCode() == 302 : "POST /login cookie: expected 302 redirect, got " + loginResp;
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert protectedResp.statusCode() == 200 : "GET /protected cookie: expected 200, got " + protectedResp;
    }

    public static void runLogout(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        http.post(serverUrl + LOGIN_PATH, Map.of("username", USERNAME, "password", PASSWORD));
        var protectedResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert protectedResp.statusCode() == 200 : "GET /protected before logout: expected 200, got " + protectedResp;
        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        assert logoutResp.statusCode() == 302 || logoutResp.statusCode() == 303 : "POST /logout: expected redirect, got " + logoutResp;
        var afterLogoutResp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert afterLogoutResp.statusCode() == 302 : "GET /protected after logout: expected 302 redirect to login, got " + afterLogoutResp;
    }
}
