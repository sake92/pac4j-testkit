package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.SessionScenarios;
import org.pac4j.testkit.TestConfigs;

class SessionSelfTest {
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

    @Test void sessionIsolation() throws Exception {
        SessionScenarios.runSessionIsolation(serverUrl);
    }

    @Test void sessionFixation() throws Exception {
        SessionScenarios.runSessionFixation(serverUrl);
    }

    @Test void sessionCookieFlags() throws Exception {
        SessionScenarios.runSessionCookieFlags(serverUrl);
    }

    @Test void concurrentSessionsSeeOwnProfile() throws Exception {
        SessionScenarios.runConcurrentSessionsSeeOwnProfile(serverUrl);
    }
}
