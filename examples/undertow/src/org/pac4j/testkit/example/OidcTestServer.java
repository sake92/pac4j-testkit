package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.handlers.ProxyPeerAddressHandler;
import io.undertow.server.handlers.SameSiteCookieHandler;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.Methods;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.undertow.handler.CallbackHandler;
import org.pac4j.undertow.handler.LogoutHandler;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class OidcTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public OidcTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/protected", SecurityHandler.build(ProfileIdHandler.INSTANCE, config));
        pathHandler.addExactPath("/callback", CallbackHandler.build(config, null));
        var logoutHandler = new LogoutHandler(config, "/");
        // RP-initiated logout: also end the session at the IdP
        logoutHandler.setCentralLogout(true);
        // logout changes state: POST only, so a link or image cannot log the user out
        pathHandler.addExactPath("/logout", ex -> {
            if (Methods.POST.equals(ex.getRequestMethod())) {
                logoutHandler.handleRequest(ex);
            } else {
                ex.setStatusCode(StatusCodes.METHOD_NOT_ALLOWED);
            }
        });

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig().setHttpOnly(true);
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            // trust X-Forwarded-* as behind a reverse proxy (only safe when the proxy sets/overwrites them)
            .setHandler(new ProxyPeerAddressHandler(new SameSiteCookieHandler(sessionHandler, "Lax")))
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
