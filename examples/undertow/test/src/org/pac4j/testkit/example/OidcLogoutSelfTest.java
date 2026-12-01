package org.pac4j.testkit.example;

import no.nav.security.mock.oauth2.MockOAuth2Server;
import org.junit.jupiter.api.*;
import org.pac4j.testkit.OidcScenarios;
import org.pac4j.testkit.TestConfigs;

class OidcLogoutSelfTest {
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

    @Test void logout() throws Exception {
        OidcScenarios.runLogout(serverUrl, mockServer);
    }

    @Test void rpInitiatedLogout() throws Exception {
        OidcScenarios.runRpInitiatedLogout(serverUrl, mockServer);
    }
}
