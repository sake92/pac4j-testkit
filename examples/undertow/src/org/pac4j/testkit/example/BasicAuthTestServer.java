package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.handlers.SameSiteCookieHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class BasicAuthTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public BasicAuthTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var okHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("OK");
        };
        var adminOkHandler = (HttpHandler) ex -> {
            ex.setStatusCode(StatusCodes.OK);
            ex.getResponseSender().send("ADMIN OK");
        };

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(okHandler, config));
        pathHandler.addExactPath("/protected/admin", SecurityHandler.build(adminOkHandler, config, null, "admin"));

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig().setHttpOnly(true);
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(new SameSiteCookieHandler(sessionHandler, "Lax"))
            .build();
        server.start();
        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }
}
