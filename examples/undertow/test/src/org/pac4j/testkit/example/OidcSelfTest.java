package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OidcScenarios;
import org.pac4j.testkit.TestConfigs;

class OidcSelfTest {
    private static MockOAuth2Server mockServer;
    private static OidcTestServer undertowServer;
    private static String serverUrl;

    @BeforeAll
    static void startServers() throws Exception {
        mockServer = new MockOAuth2Server();
        mockServer.start();
        String mockServerUrl = mockServer.baseUrl().toString();

        undertowServer = new OidcTestServer(TestConfigs.oidcConfig(mockServerUrl));
        serverUrl = undertowServer.baseUrl();
    }

    @AfterAll
    static void stopServers() {
        undertowServer.close();
        mockServer.shutdown();
    }

    @Test void unauthenticatedRedirect() throws Exception {
        OidcScenarios.runUnauthenticatedRedirect(serverUrl, mockServer.baseUrl().toString());
    }

    @Test void authorizationCodeFlow() throws Exception {
        OidcScenarios.runAuthorizationCodeFlow(serverUrl, mockServer);
    }

    @Test void authorizationCodeFlowKeepsQueryString() throws Exception {
        OidcScenarios.runAuthorizationCodeFlowKeepsQueryString(serverUrl, mockServer);
    }

    @Test void redirectUriBehindProxy() throws Exception {
        OidcScenarios.runRedirectUriBehindProxy(serverUrl, mockServer.baseUrl().toString());
    }

    @Test void callbackError() throws Exception {
        OidcScenarios.runCallbackError(serverUrl);
    }
}
