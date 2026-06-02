package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.CookieScenarios;
import org.pac4j.testkit.TestConfigs;

class CookieSelfTest {
    private static UndertowTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new UndertowTestServer(TestConfigs.cookieConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath() throws Exception { CookieScenarios.runHappyPath(serverUrl); }
    @Test void logout() throws Exception { CookieScenarios.runLogout(serverUrl); }
}
