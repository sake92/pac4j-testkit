package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OAuthScenarios;
import org.pac4j.testkit.TestConfigs;

class OAuthSelfTest {
    private static MockOAuth2Server mockServer;
    private static UndertowTestServer undertowServer;
    private static String serverUrl;

    @BeforeAll
    static void startServers() throws Exception {
        mockServer = new MockOAuth2Server();
        mockServer.start();
        String mockServerUrl = mockServer.baseUrl().toString();

        undertowServer = new UndertowTestServer(TestConfigs.oauthConfig(mockServerUrl));
        serverUrl = undertowServer.baseUrl();
    }

    @AfterAll
    static void stopServers() {
        undertowServer.close();
        mockServer.shutdown();
    }

    @Test void unauthenticatedRedirect() throws Exception {
        OAuthScenarios.runUnauthenticatedRedirect(serverUrl, mockServer.baseUrl().toString());
    }

    @Test void authorizationCodeFlow() throws Exception {
        OAuthScenarios.runAuthorizationCodeFlow(serverUrl, mockServer);
    }
}
