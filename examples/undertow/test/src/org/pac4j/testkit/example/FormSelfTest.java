package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.FormScenarios;
import org.pac4j.testkit.TestConfigs;

class FormSelfTest {
    private static FormTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new FormTestServer(TestConfigs.formConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath() throws Exception { FormScenarios.runHappyPath(serverUrl); }
    @Test void badCredentials() throws Exception { FormScenarios.runBadCredentials(serverUrl); }
    @Test void redirectWhenUnauthenticated() throws Exception { FormScenarios.runRedirectWhenUnauthenticated(serverUrl); }
    @Test void redirectAfterLogin()  throws Exception { FormScenarios.runRedirectAfterLoginToRequestedUrl(serverUrl); }
    @Test void redirectAfterLoginKeepsQueryString() throws Exception { FormScenarios.runRedirectAfterLoginKeepsQueryString(serverUrl); }
    @Test void logoutCustomRedirect() throws Exception { FormScenarios.runLogoutWithCustomRedirect(serverUrl); }
    @Test void logoutRequiresPost() throws Exception { FormScenarios.runLogoutRequiresPost(serverUrl); }
}
