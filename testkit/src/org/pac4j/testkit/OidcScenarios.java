package org.pac4j.testkit;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import no.nav.security.mock.oauth2.token.DefaultOAuth2TokenCallback;
import okhttp3.HttpUrl;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/**
 * Pre-assembled HTTP test scenarios for OAuth2/OIDC authorization code flow.
 * Requires mock-oauth2-server running. The consumer starts it before tests,
 * passes its URL, and stops it after.
 */
public final class OidcScenarios {

    private OidcScenarios() {}

    /**
     * Full authorization code flow:
     * GET /protected -> redirect to IdP -> follow redirects through
     * authorize -> callback -> /protected -> 200
     */
    public static void runAuthorizationCodeFlow(String serverUrl, MockOAuth2Server mockServer) throws IOException {
        var http = new TestHttpClient();
        mockServer.enqueueCallback(
                new DefaultOAuth2TokenCallback("default", TestConstants.USERNAME, "JWT",
                        List.of(OIDC_CLIENT_ID), Map.of("roles", TestConstants.ROLE_USER), 3600L));

        // GET /protected should initiate OAuth flow and eventually return 200
        var resp = http.getFollowRedirects(serverUrl + PROTECTED_PATH, Map.of());
        Check.profile(resp, USERNAME, "OAuth2 auth code flow");
    }

    /**
     * Authorization code flow started from a URL with a query string: after the IdP round trip
     * the browser must land on the originally requested URL, query string unchanged.
     */
    public static void runAuthorizationCodeFlowKeepsQueryString(String serverUrl, MockOAuth2Server mockServer) throws IOException {
        var http = new TestHttpClient();
        mockServer.enqueueCallback(
                new DefaultOAuth2TokenCallback("default", USERNAME, "JWT", List.of(OIDC_CLIENT_ID), Map.of(), 3600L));
        var requested = serverUrl + PROTECTED_PATH + "?" + QUERY_STRING;
        var resp = http.getFollowRedirects(requested, Map.of());
        Check.profile(resp, USERNAME, "OAuth2 auth code flow from " + PROTECTED_PATH + "?" + QUERY_STRING);
        Check.that(resp.request().equals("GET " + requested),
                "OAuth2 auth code flow must end on the originally requested URL " + requested
                        + " (query string dropped or re-encoded by the framework's request URL?), got " + resp);
    }

    /**
     * Behind a TLS-terminating reverse proxy the app sees plain http on an internal host;
     * the redirect_uri sent to the IdP must still be the public URL taken from the X-Forwarded-* headers.
     * Requires the server to be configured to trust forwarded headers, as it must be in such a deployment.
     */
    public static void runRedirectUriBehindProxy(String serverUrl, String mockOAuthServerUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of(
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", PROXY_HOST,
                "X-Forwarded-Port", "443"));
        Check.that(resp.statusCode() == 302, "GET /protected via proxy: expected 302 redirect to IdP, got " + resp);
        var location = resp.headers().get("Location");
        var authorize = location == null ? null : HttpUrl.parse(location);
        Check.that(authorize != null && location.startsWith(mockOAuthServerUrl),
                "GET /protected via proxy: expected redirect to the IdP at " + mockOAuthServerUrl + ", got " + resp);
        var expected = "https://" + PROXY_HOST + CALLBACK_PATH;
        var redirectUri = authorize.queryParameter("redirect_uri");
        Check.that(redirectUri != null && redirectUri.startsWith(expected),
                "behind a proxy (X-Forwarded-Proto: https, X-Forwarded-Host: " + PROXY_HOST + ") redirect_uri must start with "
                        + expected + ", got: " + redirectUri + ". Does the server trust X-Forwarded-* headers"
                        + " (e.g. Undertow ProxyPeerAddressHandler, Spring server.forward-headers-strategy)?");
    }

    /**
     * Verify unauthenticated access redirects to the IdP's authorize endpoint.
     */
    public static void runUnauthenticatedRedirect(String serverUrl, String mockOAuthServerUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(resp.statusCode() == 302, "GET /protected OAuth: expected 302 redirect to IdP, got " + resp);
        var location = resp.headers().get("Location");
        Check.that(location != null && location.contains(mockOAuthServerUrl) && location.contains("authorize"), "GET /protected OAuth redirect should go to IdP authorize endpoint, got: " + location);
        var authorize = HttpUrl.parse(location);
        Check.that(authorize != null, "authorize redirect is not a valid URL: " + location);
        // built from the framework's view of the request URL (WebContext): must be absolute and point back at the app
        var redirectUri = authorize.queryParameter("redirect_uri");
        Check.that(redirectUri != null && redirectUri.startsWith(serverUrl + CALLBACK_PATH),
                "redirect_uri must be the absolute app callback URL, got: " + redirectUri);
    }

    /**
     * Verify that OAuth callback errors are handled gracefully (not 200).
     * GET /callback?error=access_denied&error_description=user+denied
     */
    public static void runCallbackError(String serverUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + CALLBACK_PATH + "?error=access_denied&error_description=user+denied", Map.of());
        Check.that(resp.statusCode() != 200, "OAuth callback error: expected non-200 status, got " + resp);
        Check.that(resp.statusCode() == 302 || resp.statusCode() == 403, "OAuth callback error: expected 302 or 403, got " + resp);
        // the failed callback must not leave an authenticated session behind
        // (pac4j may answer 401 rather than redirect again: it remembers the failed attempt to avoid redirect loops)
        var after = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(after.statusCode() != 200, "GET /protected after OAuth callback error: must not be authenticated, got " + after);
    }

    // --- logout at the IdP ---

    /**
     * RP-initiated logout: POST /logout must also end the session at the IdP,
     * i.e. redirect the browser to the IdP's end_session endpoint, and clear the local session.
     */
    public static void runRpInitiatedLogout(String serverUrl, MockOAuth2Server mockServer) throws IOException {
        var http = new TestHttpClient();
        mockServer.enqueueCallback(
                new DefaultOAuth2TokenCallback("default", USERNAME, "JWT", List.of(OIDC_CLIENT_ID), Map.of(), 3600L));
        var authResp = http.getFollowRedirects(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(authResp.statusCode() == 200, "RP-initiated logout: auth flow should succeed, got " + authResp);

        var logoutResp = http.post(serverUrl + LOGOUT_PATH, Map.of());
        var location = logoutResp.headers().get("Location");
        Check.that(Check.isRedirect(logoutResp) && location != null
                        && location.startsWith(mockServer.baseUrl().toString()) && location.contains("endsession"),
                "POST /logout: expected redirect to the IdP end_session endpoint, got " + logoutResp + " Location=" + location);
        checkNotAuthenticated(http, serverUrl, "after RP-initiated logout");
    }

    private static void checkNotAuthenticated(TestHttpClient http, String serverUrl, String what) throws IOException {
        var after = http.get(serverUrl + PROTECTED_PATH, Map.of());
        Check.that(after.statusCode() == 302, what + ": /protected must still redirect to the IdP (no session), got " + after);
    }
}
