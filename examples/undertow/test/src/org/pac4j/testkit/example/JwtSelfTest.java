package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.JwtScenarios;
import org.pac4j.testkit.TestConfigs;

class JwtSelfTest {
    private static JwtTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new JwtTestServer(TestConfigs.jwtConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath()    throws Exception { JwtScenarios.runHappyPath(serverUrl); }
    @Test void missingToken() throws Exception { JwtScenarios.runMissingToken(serverUrl); }
    @Test void adminAccess()  throws Exception { JwtScenarios.runAdminAccess(serverUrl); }
    @Test void adminDenied()  throws Exception { JwtScenarios.runAdminDenied(serverUrl); }
    @Test void concurrentRequestsSeeOwnProfile() throws Exception { JwtScenarios.runConcurrentRequestsSeeOwnProfile(serverUrl); }
}
