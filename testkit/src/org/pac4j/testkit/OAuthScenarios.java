package org.pac4j.testkit;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import no.nav.security.mock.oauth2.token.DefaultOAuth2TokenCallback;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.pac4j.testkit.TestConstants.*;

/**
 * Pre-assembled HTTP test scenarios for OAuth2/OIDC authorization code flow.
 * Requires mock-oauth2-server running. The consumer starts it before tests,
 * passes its URL, and stops it after.
 */
public final class OAuthScenarios {

    private OAuthScenarios() {}

    /**
     * Full authorization code flow:
     * GET /protected -> redirect to IdP -> follow redirects through
     * authorize -> callback -> /protected -> 200
     */
    public static void runAuthorizationCodeFlow(String serverUrl, MockOAuth2Server mockServer) throws IOException {
        var http = new TestHttpClient();
        mockServer.enqueueCallback(
                new DefaultOAuth2TokenCallback("default", TestConstants.USERNAME, "test-client-id",
                        List.of("test-client-id"), Map.of("roles", TestConstants.ROLE_USER), 3600L));

        // GET /protected should initiate OAuth flow and eventually return 200
        var resp = http.getFollowRedirects(serverUrl + PROTECTED_PATH, Map.of());
        assert resp.statusCode() == 200
                : "OAuth2 auth code flow: expected 200 after full flow, got " + resp;
    }

    /**
     * Verify unauthenticated access redirects to the IdP's authorize endpoint.
     */
    public static void runUnauthenticatedRedirect(String serverUrl, String mockOAuthServerUrl) throws IOException {
        var http = new TestHttpClient();
        var resp = http.get(serverUrl + PROTECTED_PATH, Map.of());
        assert resp.statusCode() == 302
                : "GET /protected OAuth: expected 302 redirect to IdP, got " + resp;
        var location = resp.headers().get("Location");
        assert location != null && location.contains(mockOAuthServerUrl) && location.contains("authorize")
                : "GET /protected OAuth redirect should go to IdP authorize endpoint, got: " + location;
    }
}
