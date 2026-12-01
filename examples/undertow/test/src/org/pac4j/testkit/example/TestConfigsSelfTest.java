package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.TestConfigs;
import org.pac4j.testkit.TestConstants;
import org.pac4j.testkit.TestTokens;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks the testkit's own configs and tokens: invalid credentials must be rejected.
 * Not public scenarios, because pac4j (not the framework integration) decides these;
 * they guard against a testkit config that accepts too much.
 */
class TestConfigsSelfTest {
    private static JwtTestServer jwtServer;
    private static ApiKeyTestServer apiKeyServer;
    private static final HttpClient http = HttpClient.newHttpClient();

    @BeforeAll
    static void startServers() {
        jwtServer = new JwtTestServer(TestConfigs.jwtConfig());
        apiKeyServer = new ApiKeyTestServer(TestConfigs.directConfig());
    }

    @AfterAll
    static void stopServers() {
        jwtServer.close();
        apiKeyServer.close();
    }

    @Test void jwtConfigRejectsInvalidToken() throws Exception {
        assertEquals(401, get(jwtServer.baseUrl(), "Authorization", "Bearer " + TestTokens.invalidToken()));
    }

    @Test void jwtConfigRejectsExpiredToken() throws Exception {
        assertEquals(401, get(jwtServer.baseUrl(), "Authorization", "Bearer " + TestTokens.expiredToken()));
    }

    @Test void apiKeyConfigRejectsWrongKey() throws Exception {
        assertEquals(401, get(apiKeyServer.baseUrl(), "X-Api-Key", "wrong-key"));
    }

    private static int get(String baseUrl, String header, String value) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(baseUrl + TestConstants.PROTECTED_PATH)).header(header, value).build();
        return http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
